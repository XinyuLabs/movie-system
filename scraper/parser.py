"""HTML 解析模块：用 BeautifulSoup 从 HTML 中提取结构化数据

职责单一：只做解析，不负责请求和存储。
输入是 HTML 字符串，输出是 Python 字典/列表。
"""
from bs4 import BeautifulSoup
from typing import Any
import re


# ==================== 类型定义 ====================
MovieDict = dict[str, Any]
"""电影信息字典的标准字段:

字段名        类型      说明
------       ----      ----
douban_id    str       豆瓣唯一 ID
title        str       中文片名
year         str       上映年份
directors    list[str] 导演列表
actors       list[str] 主演列表（前5位）
genres       list[str] 类型标签
region       str       制片国家/地区
language     str       语言
release_date str       上映日期
runtime      str       片长
rating       float     豆瓣评分
votes        int       评分人数
summary      str       剧情简介
poster_url   str       海报图片 URL
detail_url   str       详情页 URL
"""


# ==================== 工具函数 ====================

def _clean_text(text: str | None) -> str:
    """清理文本：去空白、去多余空格"""
    if not text:
        return ''
    return ' '.join(text.strip().split()) # 先去掉首尾空格然后划分字符串再拼接，保证每块之间只有一个空格


def _safe_float(value: str | None, default: float = 0.0) -> float:
    """安全转浮点，失败返回默认值"""
    if not value:
        return default
    try:
        return float(value.strip())
    except (ValueError, TypeError):
        return default


def _safe_int(value: str | None, default: int = 0) -> int:
    """安全转整数，失败返回默认值"""
    if not value:
        return default
    try:
        return int(value.strip().replace(',', ''))
    except (ValueError, TypeError):
        return default


# ==================== 列表页解析 ====================

def parse_list_page(html: str) -> list[str]:
    """从 Top250 列表页 HTML 中提取 25 条电影详情页 URL

    每一页固定 25 部电影，通过 CSS 选择器定位。

    参数:
        html: 列表页的完整 HTML

    返回:
        list[str]: 25 条详情页 URL

    用法:
        urls = parse_list_page(html)
        print(f'找到 {len(urls)} 部电影')
    """
    soup = BeautifulSoup(html, 'lxml')
    items = soup.select('.grid_view .item')

    urls: list[str] = []
    for item in items:
        tag_a = item.select_one('.hd a')
        if tag_a and tag_a.get('href'):
            urls.append(str(tag_a['href']))

    return urls


# ==================== 详情页解析 ====================

def parse_detail_page(html: str, detail_url: str = '') -> MovieDict:
    """从电影详情页 HTML 中提取完整信息

    提取 15+ 个字段，覆盖豆瓣电影详情页所有关键信息。
    使用 BeautifulSoup 的 CSS 选择器和属性选择器定位元素。

    参数:
        html:       详情页的完整 HTML
        detail_url: 详情页 URL（回填用）

    返回:
        MovieDict: 包含电影完整信息的字典

    用法:
        movie = parse_detail_page(html, 'https://movie.douban.com/subject/1292052/')
        print(movie['title'], movie['rating'])
    """
    soup = BeautifulSoup(html, 'lxml')

    # ---------- 基本信息 ----------
    title_elem = soup.select_one('h1 span[property="v:itemreviewed"]')
    title: str = title_elem.text.strip() if title_elem else ''

    year_elem = soup.select_one('h1 .year')
    year: str = year_elem.text.strip().strip('()') if year_elem else ''

    # ---------- ID ----------
    douban_id: str = ''
    if detail_url:
        match = re.search(r'/subject/(\d+)', detail_url)
        if match:
            douban_id = match.group(1)

    # ---------- 信息区 (#info) ----------
    info_elem = soup.select_one('#info')

    # 导演（豆瓣 HTML 使用 rel="v:directedBy" 属性）
    director_elems = info_elem.select('a[rel="v:directedBy"]') if info_elem else []
    directors: list[str] = [a.text.strip() for a in director_elems if a.text.strip()]

    # 主演（豆瓣 HTML 使用 rel="v:starring" 属性，取前 5 位）
    actor_elems = info_elem.select('a[rel="v:starring"]') if info_elem else []
    actors: list[str] = [a.text.strip() for a in actor_elems if a.text.strip()][:5]

    # 类型（豆瓣 HTML 使用 rel="v:genre" 或 property="v:genre"）
    genre_elems = info_elem.select('[rel="v:genre"], [property="v:genre"]') if info_elem else []
    genres: list[str] = [g.text.strip() for g in genre_elems if g.text.strip()]

    # 从 info 纯文本中抽取制片国家、语言、又名
    info_text: str = info_elem.get_text('\n', strip=True) if info_elem else ''
    info_lines: list[str] = [line.strip() for line in info_text.split('\n') if line.strip()]

    region: str = ''
    language: str = ''
    aka: str = ''

    for i, line in enumerate(info_lines):
        if line.startswith('制片国家'):
            region = info_lines[i + 1] if i + 1 < len(info_lines) else ''
        elif line.startswith('语言'):
            language = info_lines[i + 1] if i + 1 < len(info_lines) else ''
        elif line.startswith('又名'):
            # 又名可能在下一行或多行
            parts = []
            for j in range(i + 1, len(info_lines)):
                if not info_lines[j] or any(k in info_lines[j] for k in ['IMDb', '片长', '上映']):
                    break
                parts.append(info_lines[j])
            aka = ' / '.join(parts)

    # 上映日期
    date_elem = info_elem.select_one('[property="v:initialReleaseDate"]') if info_elem else None
    release_date: str = date_elem.text.strip() if date_elem else ''

    # 片长
    runtime_elem = info_elem.select_one('[property="v:runtime"]') if info_elem else None
    runtime: str = runtime_elem.text.strip() if runtime_elem else ''

    # ---------- 评分 ----------
    rating_elem = soup.select_one('strong[property="v:average"]')
    rating: float = _safe_float(rating_elem.text.strip() if rating_elem else None)

    votes_elem = soup.select_one('span[property="v:votes"]')
    votes: int = _safe_int(votes_elem.text.strip() if votes_elem else None)

    # ---------- 剧情简介 ----------
    summary_elem = soup.select_one('[property="v:summary"]')
    summary: str = _clean_text(summary_elem.text) if summary_elem else ''

    # ---------- 海报 ----------
    poster_elem = soup.select_one('img[rel="v:image"]')
    poster_url: str = str(poster_elem.get('src', '')) if poster_elem else ''

    # ---------- 组装结果 ----------
    return {
        'douban_id':   douban_id,
        'title':       title,
        'year':        year,
        'directors':   directors,
        'actors':      actors,
        'genres':      genres,
        'region':      region,
        'language':    language,
        'release_date': release_date,
        'runtime':     runtime,
        'aka':         aka,
        'rating':      rating,
        'votes':       votes,
        'summary':     summary,
        'poster_url':  poster_url,
        'detail_url':  detail_url,
    }
