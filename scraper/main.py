"""爬虫入口：编排 Playwright 爬取全流程

启动流程:
  1. 初始化浏览器
  2. 遍历 10 页 Top250 列表
  3. 对每部电影打开详情页，解析数据
  4. 下载海报
  5. 保存 JSON
  6. 打印统计报告

用法:
    python scraper/main.py

依赖:
    pip install playwright beautifulsoup4 lxml
    python -m playwright install msedge
"""
import time
import os
import sys
from typing import Any

from config import (
    BASE_URL,
    MAX_PAGES,
    ITEMS_PER_PAGE,
    DATA_DIR,
    POSTER_DIR,
    RESUME_FILE,
    MIN_DELAY,
    MAX_DELAY,
)
from spider import (
    create_browser, close_browser,
    fetch_list_page, fetch_detail_page,
    download_poster, polite_sleep,
)
from parser import parse_list_page, parse_detail_page
from utils import save_json, load_json, extract_existing_ids


# ==================== 进度显示 ====================

def progress_bar(current: int, total: int, prefix: str = '', bar_len: int = 30) -> str:
    """生成 ASCII 进度条字符串

    不包含特殊符号，兼容任何终端。

    参数:
        current: 当前进度
        total:   总进度
        prefix:  前缀说明文字
        bar_len: 进度条字符长度

    返回:
        格式化进度字符串

    示例输出:
        [  50%] [==============-------------] 5/10  page 2
    """
    percent = int(current / total * 100) if total > 0 else 0
    filled = int(bar_len * current / total) if total > 0 else 0
    bar = '#' * filled + '.' * (bar_len - filled)
    return f'[{percent:3d}%] [{bar}] {current}/{total}  {prefix}'


# ==================== 核心爬取流程 ====================

def crawl_all_pages() -> list[dict[str, Any]]:
    """爬取所有页面的电影数据

    完整流程:
        1. 加载断点续爬数据
        2. 循环 10 页列表页
        3. 每页 25 部电影，逐部爬取详情
        4. 实时保存，支持中断续爬

    返回:
        list[dict]: 所有爬取成功的电影字典

    用法:
        movies = crawl_all_pages()
        print(f'共爬取 {len(movies)} 部电影')
    """
    all_start = time.time()

    # ---------- 创建输出目录 ----------
    os.makedirs(DATA_DIR, exist_ok=True)
    os.makedirs(POSTER_DIR, exist_ok=True)

    # ---------- 断点续爬 ----------
    existing_ids: set[str] = extract_existing_ids(RESUME_FILE)
    all_movies: list[dict] = load_json(RESUME_FILE)
    total_skip: int = len(existing_ids)
    total_movies: int = MAX_PAGES * ITEMS_PER_PAGE

    print(f'\n目标: {total_movies} 部电影')
    print(f'已爬: {total_skip} 部 (续爬模式)')
    print(f'剩余: {total_movies - total_skip} 部')
    print('=' * 50)

    # ---------- 启动浏览器 ----------
    pw, browser, context = create_browser()
    page = context.new_page()

    success_count: int = 0
    fail_count: int = 0
    total_new: int = 0

    try:
        # ========== 1. 遍历所有分页 ==========
        for page_idx in range(MAX_PAGES):
            # 获取列表页
            print(f'\n--- 第 {page_idx + 1}/{MAX_PAGES} 页 ---')
            list_html = fetch_list_page(page, page_idx)
            if not list_html:
                print(f'  [X] 第 {page_idx + 1} 页获取失败，跳过')
                continue

            movie_urls: list[str] = parse_list_page(list_html)
            print(f'  解析到 {len(movie_urls)} 条电影链接')

            # ========== 2. 遍历本页的每部电影 ==========
            for i, url in enumerate(movie_urls):
                # 断点续爬：检查是否已爬
                import re
                id_match = re.search(r'/subject/(\d+)', url)
                douban_id = id_match.group(1) if id_match else ''

                if douban_id in existing_ids:
                    continue

                # 进度条
                processed = total_skip + total_new
                bar = progress_bar(
                    processed, total_movies,
                    f'page {page_idx + 1}  movie {i + 1}/{ITEMS_PER_PAGE}'
                )
                print(f'\r{bar}', end='', flush=True)

                # 获取详情页
                detail_html = fetch_detail_page(page, str(url))
                if not detail_html:
                    fail_count += 1
                    continue

                # 解析数据
                movie = parse_detail_page(detail_html, str(url))
                if not movie.get('title'):
                    fail_count += 1
                    continue

                # 下载海报
                poster_path = os.path.join(POSTER_DIR, f'{douban_id}.jpg')
                if movie.get('poster_url'):
                    download_poster(movie['poster_url'], poster_path)

                # 保存到内存
                all_movies.append(movie)
                total_new += 1

                # 实时写入磁盘
                save_json(all_movies, RESUME_FILE)

                # 礼貌等待
                polite_sleep()

            # 每页结束后换行
            print()

        # ========== 3. 最终保存 ==========
        save_json(all_movies, RESUME_FILE)
        success_count = total_new

    except KeyboardInterrupt:
        print('\n\n[!] 用户中断，正在保存已爬取的数据...')
        save_json(all_movies, RESUME_FILE)
        print(f'[OK] 已保存 {len(all_movies)} 部电影到 {RESUME_FILE}')

    except Exception as e:
        print(f'\n[X] 爬取异常: {e}')
        save_json(all_movies, RESUME_FILE)
        print(f'[OK] 已保存 {len(all_movies)} 部电影到 {RESUME_FILE}')
        raise

    finally:
        close_browser(pw, browser)

    # ========== 统计报告 ==========
    elapsed = time.time() - all_start
    print('\n' + '=' * 50)
    print('爬取完成 - 统计报告')
    print('=' * 50)
    print(f'  总目标:  {total_movies} 部')
    print(f'  新爬取:  {success_count} 部')
    print(f'  跳过:    {total_skip} 部 (续爬)')
    print(f'  失败:    {fail_count} 部')
    print(f'  总计:    {len(all_movies)} 部')
    print(f'  耗时:    {elapsed:.1f} 秒')
    print('=' * 50)

    return all_movies


# ==================== 入口 ====================

def main() -> None:
    """主入口函数

    直接运行本文件时调用此函数。
    支持通过命令行参数指定最大页码。

    用法:
        python scraper/main.py          # 爬全部 10 页
        python scraper/main.py --pages 3  # 只爬前 3 页
    """
    # 简单的命令行参数支持
    global MAX_PAGES
    if '--pages' in sys.argv:
        idx = sys.argv.index('--pages')
        if idx + 1 < len(sys.argv):
            try:
                MAX_PAGES = int(sys.argv[idx + 1])
                print(f'[i] 自定义页码: {MAX_PAGES} 页')
            except ValueError:
                pass

    print(f'豆瓣 Top250 电影爬虫 (Playwright)')
    print(f'目标: {BASE_URL}')
    print(f'数据: {DATA_DIR}')
    print(f'海报: {POSTER_DIR}')
    print('=' * 50)

    crawl_all_pages()


if __name__ == '__main__':
    main()
