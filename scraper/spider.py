"""Playwright 浏览器管理器：负责浏览器生命周期和页面获取

替代原来的 requests + Session 方案。
用真实 Edge 浏览器打开页面，自动通过豆瓣的 PoW 反爬挑战。
"""
import os
import time
import random
from typing import Tuple

import requests

from playwright.sync_api import (
    sync_playwright,
    Browser,
    BrowserContext,
    Page,
    Playwright,
    TimeoutError as PwTimeout,
)

from config import (
    BROWSER_CHANNEL,
    HEADLESS,
    USER_DATA_DIR,
    SLOW_MO,
    PAGE_LOAD_TIMEOUT,
    MIN_DELAY,
    MAX_DELAY,
    POSTER_DIR,
    POSTER_HEADERS,
    POSTER_TIMEOUT,
)


# ==================== 类型别名 ====================
BrowserPack = Tuple[Playwright, Browser, BrowserContext]
"""浏览器三件套：(Playwright 实例, 浏览器, 浏览器上下文)"""


# ==================== 浏览器生命周期 ====================

def create_browser() -> BrowserPack:
    """启动 Edge 浏览器并返回 (playwright, browser, context)

    首次运行会自动下载 Edge 驱动（约 150MB）。
    如果设置了 USER_DATA_DIR，会复用你的浏览器登录态。

    用法:
        pw, browser, context = create_browser()
        page = context.new_page()
        # ... 用 page 爬取 ...
        close_browser(pw, browser)
    """
    print('  [...] 正在启动 Edge 浏览器...')

    p = sync_playwright().start()

    browser = p.chromium.launch(
        channel=BROWSER_CHANNEL,   # 用你电脑上已安装的 Edge
        headless=HEADLESS,          # 是否显示窗口
        slow_mo=SLOW_MO,            # 操作间延迟
    )

    context_options = {}
    if USER_DATA_DIR:
        # 复用已有用户数据（保持登录态）
        context_options['user_data_dir'] = USER_DATA_DIR

    if context_options:
        context = browser.new_context(**context_options)
    else:
        context = browser.new_context(
            viewport={'width': 1280, 'height': 720},
            user_agent=(
                'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                'AppleWebKit/537.36 (KHTML, like Gecko) '
                'Chrome/125.0.0.0 Safari/537.36'
            ),
        )

    print('  [OK] 浏览器启动完成')
    return p, browser, context


def close_browser(pw: Playwright, browser: Browser) -> None:
    """关闭浏览器，释放资源

    每次爬取结束后必须调用，否则进程会一直挂着。

    用法:
        close_browser(pw, browser)
    """
    print('  [...] 正在关闭浏览器...')
    browser.close()
    pw.stop()
    print('  [OK] 浏览器已关闭')


# ==================== 页面获取 ====================

def polite_sleep() -> None:
    """礼貌等待：在两次请求之间随机休眠

    模仿人类浏览节奏，降低被反爬识别的概率。
    间隔区间在 config.MIN_DELAY ~ config.MAX_DELAY 之间随机。
    """
    delay = random.uniform(MIN_DELAY, MAX_DELAY)
    time.sleep(delay)


def fetch_page(page: Page, url: str) -> str | None:
    """用浏览器打开页面，返回渲染完成的 HTML

    Playwright 的真实浏览器会自动处理：
        1. 豆瓣的 PoW (Proof-of-Work) JavaScript 挑战
        2. 重定向（如果有）
        3. 动态内容加载

    核心策略：
        - 列表页（/top250）：无 PoW，load 事件后即可取内容
        - 详情页（/subject/***）：有 PoW 挑战，goto 返回后页面可能
        立刻重定向到挑战页，再重定向回来。所以不依赖状态码，
        而是统一等待 #wrapper 元素（豆瓣真实页面容器）出现。

    参数:
        page: Playwright 页面对象（由 context.new_page() 创建）
        url:  要访问的完整 URL

    返回:
        HTML 字符串（成功） | None（失败）

    用法:
        html = fetch_page(page, 'https://movie.douban.com/top250')
        if html:
            print(f'获取到 {len(html)} 字节')
    """
    try:
        # 发起导航，用 domcontentloaded 快速拿到控制权
        response = page.goto(url, wait_until='domcontentloaded',
                                timeout=PAGE_LOAD_TIMEOUT)

        if response is None:
            print(f'  [X] 无响应: {url}')
            return None

        # 等待豆瓣真实页面容器 #wrapper 出现
        # 不管是 200、403 还是重定向，最终 PoW 通过后都会出现
        try:
            page.wait_for_selector('#wrapper', timeout=PAGE_LOAD_TIMEOUT)
            page.wait_for_timeout(300)  # 等异步渲染收尾
        except PwTimeout:
            print(f'  [X] #wrapper 超时（页面可能被拦截）: {url}')
            return None

        # 页面已稳定，获取 HTML
        html: str = page.evaluate('document.documentElement.outerHTML')

        if len(html) < 2000:
            print(f'  [!] 页面内容异常（仅 {len(html)} 字节）: {url}')
            return None

        return html

    except PwTimeout:
        print(f'  [X] 页面加载超时: {url}')
        return None
    except Exception as e:
        print(f'  [X] 页面加载异常: {e}')
        return None

def fetch_list_page(page: Page, page_index: int) -> str | None:
    """获取指定页码的 Top250 列表页

    豆瓣列表页通过 URL 参数 ?start=N 控制分页。

    参数:
        page:       Playwright 页面对象
        page_index: 页码（从 0 开始），每页 25 条

    返回:
        HTML 字符串 | None

    用法:
        html = fetch_list_page(page, 2)  # 第 3 页
    """
    url = f'https://movie.douban.com/top250?start={page_index * 25}'
    return fetch_page(page, url)


def fetch_detail_page(page: Page, detail_url: str) -> str | None:
    """获取电影详情页

    豆瓣详情页是反爬最严格的页面，会触发 PoW 挑战。
    Playwright 的真实浏览器引擎自动执行 JavaScript 解答挑战。

    参数:
        page:        Playwright 页面对象
        detail_url:  电影详情页 URL，如 /subject/1292052/

    返回:
        HTML 字符串 | None
    """
    return fetch_page(page, detail_url)


# ==================== 海报下载 ====================


def download_poster(poster_url: str, save_path: str) -> bool:
    """用 requests 下载单张海报图片到本地

    海报 CDN 没有反爬，用轻量 requests 比 Playwright 更合适。
    自动创建父目录。

    参数:
        poster_url: 海报图片 URL
        save_path:  保存路径（含文件名）

    返回:
        True = 下载成功，False = 下载失败
    """
    try:
        os.makedirs(os.path.dirname(save_path), exist_ok=True)
        resp = requests.get(
            poster_url,
            headers=POSTER_HEADERS,
            timeout=POSTER_TIMEOUT,
        )
        if resp.status_code != 200:
            print(f'  [X] 海报下载 HTTP {resp.status_code}: {poster_url}')
            return False
        with open(save_path, 'wb') as f:
            f.write(resp.content)
        return True
    except requests.RequestException as e:
        print(f'  [X] 海报下载异常: {e}')
        return False


def download_all_posters(movies: list[dict], poster_dir: str = '') -> dict[str, bool]:
    """批量下载所有电影的海报

    遍历电影列表，对每部有海报 URL 的电影执行下载。
    海报保存为 {poster_dir}/{douban_id}.jpg。

    参数:
        movies:     电影字典列表（必须含 douban_id 和 poster_url）
        poster_dir: 海报保存目录，默认使用 POSTER_DIR

    返回:
        {douban_id: 是否成功}
    """
    target_dir = poster_dir or POSTER_DIR
    results: dict[str, bool] = {}
    for movie in movies:
        douban_id = movie.get('douban_id', '')
        poster_url = movie.get('poster_url', '')
        if not douban_id or not poster_url:
            continue
        save_path = os.path.join(target_dir, f'{douban_id}.jpg')
        results[douban_id] = download_poster(poster_url, save_path)
    return results
