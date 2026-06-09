# 豆瓣 Top250 爬虫学习计划

## TL;DR
> **目标**：先跑通爬虫核心流程，后续再深入学习更多场景。
> **学习路线**：发请求 → 解析 HTML → 提取数据 → 存 JSON → 下载海报 → 对接项目
> **技术栈**：Python + `requests` + `BeautifulSoup`
> **数据源**：豆瓣电影 Top250（首批 10-20 条）
> **产出**：可复用的爬虫脚本 `scraper.py` + JSON 数据文件 + 海报图片

## 前置准备

### 环境要求
- Python 3.8+（终端运行 `python --version` 确认）
- pip（终端运行 `pip --version` 确认）
- 能正常访问 `movie.douban.com`

### 安装依赖
```bash
pip install requests beautifulsoup4 lxml
```

- `requests` — 发 HTTP 请求，拿网页内容
- `beautifulsoup4` — 解析 HTML，提取数据
- `lxml` — 底层解析器，比 Python 自带的 `html.parser` 更快

---

## 学习步骤

### Step 1：发送第一个 HTTP 请求

**学习目标**：理解 HTTP GET 请求 + 响应状态码 + 网页源码

新建文件 `scraper.py`（放在项目根目录或 `backend/` 下都行）：

```python
import requests

# 目标页面：豆瓣 Top250
url = 'https://movie.douban.com/top250'

# === 为什么要设置 Headers？ ===
# 豆瓣会检查请求的 User-Agent，发现是爬虫就拒绝响应（返回 418 或 403）
# 所以我们要"假装"自己是浏览器
headers = {
    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                  'AppleWebKit/537.36 (KHTML, like Gecko) '
                  'Chrome/125.0.0.0 Safari/537.36'
}

# 发 GET 请求
resp = requests.get(url, headers=headers)

# 检查状态码
print(f'状态码: {resp.status_code}')  # 200 说明成功

# 打印前 500 个字符，看看拿到的 HTML 长什么样
print(resp.text[:500])
```

**验证点**：
- ✅ `状态码: 200` — 要是 403/418 说明被反爬拦截了，检查 User-Agent
- ✅ 能看到 HTML 源码（以 `<!DOCTYPE html>` 开头）

---

### Step 2：用 BeautifulSoup 解析 HTML

**学习目标**：理解 DOM 树、CSS 选择器、如何定位元素

接续上面的代码：

```python
from bs4 import BeautifulSoup

# 用 BeautifulSoup 解析 HTML
soup = BeautifulSoup(resp.text, 'lxml')

# === 找到所有电影条目 ===
# 在豆瓣 Top250 页面，每部电影在一个 class="item" 的 div 里
# .select() 支持 CSS 选择器语法
items = soup.select('.grid_view .item')

print(f'本页找到 {len(items)} 部电影')  # 应该是 25
print('---')

# 先看第一部电影的结构，方便理解
first = items[0]
print(first.prettify()[:1000])  # 打印格式化后的 HTML
```

执行后观察输出的 HTML 结构，你会看到：
- 标题在 `.hd` 下的 `.title` 里
- 评分在 `.star` 下的 `.rating_num` 里
- 海报图片在 `.pic` 下的 `img` 的 `src` 属性里

**验证点**：
- ✅ `本页找到 25 部电影`
- ✅ 能看到电影的 HTML 结构

---

### Step 3：提取单部电影数据

**学习目标**：用 BeautifulSoup 方法精准提取文本和属性

```python
# 提取第一部电影的信息
first = items[0]

# === 标题 ===
# <span class="title">肖申克的救赎</span>
title = first.select_one('.title').text
# select_one 返回第一个匹配的元素，.text 取里面的文本

# === 评分 ===
# <span class="rating_num">9.7</span>
rating = first.select_one('.rating_num').text

# === 评价人数 ===
# <span>1384700人评价</span>
# .contents 获取所有子节点，取最后一个（文本节点）
people = first.select_one('.star span:last-child').text

# === 海报图片 URL ===
# <img src="https://..." width="100">
# img 的 src 属性就是图片链接
poster = first.select_one('.pic img')['src']

# === 简介信息 ===
# 简介在 .bd 下的 p 里，第一个 p 包含导演/主演/年份
# 第二个 p（如果有）是名言台词
info_p = first.select_one('.bd p')
info_text = info_p.text.strip()
# 示例输出: '导演: 弗兰克·德拉邦特 Frank Darabont\u3000主演: 蒂姆·罗宾斯 Tim Robbins /...\n   1994\u3000/ 美国\u3000/ 犯罪 剧情'

# === 输出验证 ===
print(f'标题: {title}')
print(f'评分: {rating}')
print(f'评价人数: {people}')
print(f'海报: {poster}')
print(f'简介: {info_text[:100]}...')
```

**验证点**：
- ✅ 标题正确（"肖申克的救赎"）
- ✅ 评分正确（"9.7"）
- ✅ 海报 URL 以 `https://` 开头

---

### Step 4：提取所有电影 + 结构化数据

**学习目标**：循环处理、数据清洗、组装成字典

```python
import re

def parse_movie(item):
    """解析单部电影条目，返回结构化字典"""
    
    # 标题（可能有中英文两个 title 标签）
    title_tag = item.select_one('.title')
    title = title_tag.text.strip() if title_tag else ''
    
    # 英文标题（如果有的话）
    eng_title_tag = item.select_one('.title:last-child')
    eng_title = eng_title_tag.text.strip() if eng_title_tag else ''
    
    # 评分
    rating = item.select_one('.rating_num').text.strip()
    
    # 评价人数：从 "1384700人评价" 提取数字
    people_text = item.select_one('.star span:last-child').text
    people = re.search(r'(\d+)', people_text)  # 正则提取数字
    people_count = int(people.group(1)) if people else 0
    
    # 海报
    poster = item.select_one('.pic img')['src']
    
    # 详情页链接（后续可以爬取更详细的信息）
    link = item.select_one('.hd a')['href']
    
    # 提取豆瓣电影 ID（从链接中）
    movie_id = re.search(r'(\d+)', link).group(1)
    
    return {
        'id': movie_id,
        'title': title,
        'eng_title': eng_title.replace('\u3000/\u3000'.encode().decode(), '').strip('/ '),
        'rating': float(rating),
        'rating_people': people_count,
        'poster_url': poster,
        'detail_url': link,
    }

# 应用到所有电影
movies = [parse_movie(item) for item in items]

# 打印结果
for m in movies:
    print(f"{m['id']} | {m['title']} | {m['rating']} | {m['poster_url']}")
```

**验证点**：
- ✅ 输出 25 条电影记录
- ✅ 每条记录 id、title、rating 都不为空
- ✅ 评分是数字类型（`float`）

---

### Step 5：获取详细描述（导演、演员、简介）

**学习目标**：字符串解析、多字段提取

豆瓣 Top250 列表页的 `.bd p` 文本格式比较固定，可以解析：

```python
def parse_bd_info(item):
    """从 .bd 区域提取详细信息"""
    bd = item.select_one('.bd')
    if not bd:
        return {}
    
    # 获取第一个 p 标签（包含导演/主演/年份/地区/类型）
    p_text = bd.select_one('p').text.strip()
    
    # === 数据格式示例 ===
    # '导演: 弗兰克·德拉邦特 Frank Darabont\u3000主演: 蒂姆·罗宾斯 Tim Robbins /...\n   1994\u3000/ 美国\u3000/ 犯罪 剧情'
    
    # 按换行符分割
    lines = p_text.split('\n')
    
    # 第一行：导演和演员信息
    line1 = lines[0].strip()
    
    # 提取导演（"导演: xxx" 部分）
    director = ''
    if '导演:' in line1:
        director = line1.split('导演:')[1].split('主演:')[0].strip()
    
    # 提取主演（"主演: xxx" 部分）
    casts = ''
    if '主演:' in line1:
        casts_part = line1.split('主演:')[1].strip()
        # 主演之间用 " / " 分隔
        casts = [c.strip() for c in casts_part.replace('\u3000', ' ').split('/')]
    
    # 第二行：年份 / 地区 / 类型
    line2 = lines[1].strip() if len(lines) > 1 else ''
    parts = [p.strip() for p in line2.split('/')]
    
    year = parts[0] if len(parts) > 0 else ''
    region = parts[1] if len(parts) > 1 else ''
    genre = parts[2] if len(parts) > 2 else ''
    
    # === 名言引语（第二个 p 标签，如果存在） ===
    quote_tag = bd.select_one('p.quote .inq')
    quote = quote_tag.text.strip() if quote_tag else ''
    
    return {
        'director': director,
        'casts': casts,
        'year': year,
        'region': region,
        'genre': genre,
        'quote': quote,
    }
```

然后更新 `parse_movie` 函数添加这些字段：

```python
def parse_movie(item):
    # ...前面的代码...
    
    # 合并详细信息
    info = parse_bd_info(item)
    movie.update(info)
    
    return movie
```

**验证点**：
- ✅ 第一部电影的导演是"弗兰克·德拉邦特 Frank Darabont"
- ✅ 主演是列表类型，不为空
- ✅ 年份字段提取正确（"1994"）

---

### Step 6：处理分页

**学习目标**：URL 参数构造、循环爬取、请求间隔

豆瓣 Top250 的分页规则：
- 第1页：`?start=0`
- 第2页：`?start=25`
- 第3页：`?start=50`
- 共10页，每页25条

```python
import time
import random

def scrape_top250(pages=1):
    """爬取豆瓣 Top250，pages 控制爬多少页"""
    
    all_movies = []
    headers = {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                      'AppleWebKit/537.36 (KHTML, like Gecko) '
                      'Chrome/125.0.0.0 Safari/537.36'
    }
    
    for page in range(pages):
        start = page * 25
        url = f'https://movie.douban.com/top250?start={start}'
        
        print(f'正在爬取第 {page + 1} 页 (start={start})...')
        
        resp = requests.get(url, headers=headers)
        
        if resp.status_code != 200:
            print(f'请求失败: {resp.status_code}')
            break
        
        soup = BeautifulSoup(resp.text, 'lxml')
        items = soup.select('.grid_view .item')
        
        for item in items:
            movie = parse_movie(item)
            all_movies.append(movie)
        
        print(f'  本页获取 {len(items)} 部电影')
        
        # === 关键：请求间隔 ===
        # 爬太快会被封 IP，每页之间等 1-2 秒
        if page < pages - 1:  # 最后一页不用等
            sleep_time = random.uniform(1, 2)  # 随机 1~2 秒
            print(f'  等待 {sleep_time:.1f} 秒...')
            time.sleep(sleep_time)
    
    return all_movies

# 先爬 1 页试水（25条）
movies = scrape_top250(pages=1)
print(f'共获取 {len(movies)} 部电影')
```

**验证点**：
- ✅ 爬第1页返回 25 条
- ✅ 爬 3 页返回 75 条
- ✅ 爬完第1页后停顿了 1-2 秒再爬第2页

---

### Step 7：存储到 JSON 文件

**学习目标**：JSON 序列化与文件操作

```python
import json
from datetime import datetime

def save_to_json(movies, filename=None):
    """保存电影数据到 JSON 文件"""
    if filename is None:
        # 默认文件名带时间戳，避免覆盖
        timestamp = datetime.now().strftime('%Y%m%d_%H%M%S')
        filename = f'douban_top250_{timestamp}.json'
    
    # 准备要存的数据结构
    data = {
        'total': len(movies),
        'timestamp': datetime.now().isoformat(),
        'source': '豆瓣电影 Top250',
        'movies': movies,
    }
    
    # 写入文件（ensure_ascii=False 让中文正常显示）
    with open(filename, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    
    print(f'数据已保存到 {filename}')
    return filename

# 使用
save_to_json(movies)
```

用编辑器打开生成的 JSON 文件，确认数据格式正确。

**验证点**：
- ✅ 文件成功生成，文件名含时间戳
- ✅ 打开文件能看到完整的中文数据（不是 `\uXXXX` 转义）
- ✅ JSON 格式正确（可以用 `json.load()` 重新读取）

---

### Step 8：下载海报图片

**学习目标**：文件下载、目录管理、错误处理

```python
import os

def download_posters(movies, save_dir='posters'):
    """
    下载海报图片到本地
    - movies: 电影列表
    - save_dir: 图片保存目录
    """
    # 创建目录（如果不存在）
    os.makedirs(save_dir, exist_ok=True)
    
    headers = {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                      'AppleWebKit/537.36 (KHTML, like Gecko) '
                      'Chrome/125.0.0.0 Safari/537.36'
    }
    
    for movie in movies:
        movie_id = movie['id']
        poster_url = movie['poster_url']
        
        # 从 URL 推断文件扩展名（通常是 .jpg）
        ext = os.path.splitext(poster_url)[1]
        if not ext:
            ext = '.jpg'
        
        # 文件名：电影ID_标题.jpg
        # 去掉标题中的非法文件名字符
        safe_title = ''.join(c for c in movie['title'] 
                           if c.isalnum() or c in ' _-').strip()
        filename = f"{movie_id}_{safe_title}{ext}"
        filepath = os.path.join(save_dir, filename)
        
        # 如果图片已存在，跳过（断点续传）
        if os.path.exists(filepath):
            print(f'  跳过（已存在）: {filename}')
            continue
        
        try:
            # 下载图片
            resp = requests.get(poster_url, headers=headers, timeout=10)
            
            if resp.status_code == 200:
                with open(filepath, 'wb') as f:
                    f.write(resp.content)
                print(f'  ✓ 下载: {filename}')
            else:
                print(f'  ✗ 下载失败({resp.status_code}): {filename}')
            
            # === 关键：下载图片也要控制频率 ===
            time.sleep(random.uniform(0.5, 1))
            
        except Exception as e:
            print(f'  ✗ 下载异常: {filename} - {e}')

# 使用
download_posters(movies)
```

运行后检查 `posters/` 目录是否生成图片文件。

**豆瓣防盗链提示**：如果豆瓣对图片做了 Referer 防盗链，可以在请求海报时加上 Referer header：

```python
headers = {
    'User-Agent': '...',
    'Referer': 'https://movie.douban.com/'  # 假装来自豆瓣页面
}
```

**验证点**：
- ✅ `posters/` 目录创建成功
- ✅ 图片文件成功下载（可以用系统图片查看器打开）
- ✅ 文件名格式：`movieId_标题.jpg`

---

### Step 9：完整的爬虫脚本

整合前面的所有功能成一个完整的脚本：

```python
"""
豆瓣电影 Top250 爬虫
学习用，请控制合理请求频率
"""

import requests
from bs4 import BeautifulSoup
import json
import os
import time
import random
import re
from datetime import datetime

# === 配置 ===
HEADERS = {
    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                  'AppleWebKit/537.36 (KHTML, like Gecko) '
                  'Chrome/125.0.0.0 Safari/537.36'
}
BASE_URL = 'https://movie.douban.com/top250'
POSTER_DIR = 'posters'
REQUEST_DELAY = (1, 2)  # 请求间隔范围（秒）


def parse_movie(item):
    """解析单部电影"""
    # 标题
    title = item.select_one('.title').text.strip()
    
    # 评分
    rating = float(item.select_one('.rating_num').text.strip())
    
    # 评价人数
    people_text = item.select_one('.star span:last-child').text
    people = int(re.search(r'(\d+)', people_text).group(1))
    
    # 海报
    poster = item.select_one('.pic img')['src']
    
    # 详情链接和 ID
    link = item.select_one('.hd a')['href']
    movie_id = re.search(r'(\d+)', link).group(1)
    
    # BD 信息
    bd = item.select_one('.bd')
    p_text = bd.select_one('p').text.strip()
    lines = p_text.split('\n')
    line1 = lines[0].strip()
    line2 = lines[1].strip() if len(lines) > 1 else ''
    
    # 导演
    director = ''
    if '导演:' in line1:
        director = line1.split('导演:')[1].split('主演:')[0].strip() if '主演:' in line1 else line1.split('导演:')[1].strip()
    
    # 主演
    casts = []
    if '主演:' in line1:
        casts = [c.strip() for c in line1.split('主演:')[1].replace('\u3000', ' ').split('/') if c.strip()]
    
    # 年份 / 地区 / 类型
    parts = [p.strip() for p in line2.split('/')]
    year = parts[0] if len(parts) > 0 else ''
    region = parts[1] if len(parts) > 1 else ''
    genre = parts[2] if len(parts) > 2 else ''
    
    # 经典台词
    quote_tag = bd.select_one('p.quote .inq')
    quote = quote_tag.text.strip() if quote_tag else ''
    
    return {
        'id': movie_id,
        'title': title,
        'rating': rating,
        'rating_people': people,
        'director': director,
        'casts': casts,
        'year': year,
        'region': region,
        'genre': genre,
        'poster_url': poster,
        'detail_url': link,
        'quote': quote,
    }


def scrape_page(start):
    """爬取单页（start=0, 25, 50...）"""
    url = f'{BASE_URL}?start={start}'
    resp = requests.get(url, headers=HEADERS)
    
    if resp.status_code != 200:
        print(f'  请求失败: HTTP {resp.status_code}')
        return []
    
    soup = BeautifulSoup(resp.text, 'lxml')
    items = soup.select('.grid_view .item')
    
    return [parse_movie(item) for item in items]


def scrape_top250(pages=1):
    """爬取 Top250"""
    all_movies = []
    
    for page in range(pages):
        start = page * 25
        print(f'🔄 第 {page + 1} 页 (start={start})')
        
        movies = scrape_page(start)
        all_movies.extend(movies)
        print(f'  ✓ 获取 {len(movies)} 部电影')
        
        if page < pages - 1:
            delay = random.uniform(*REQUEST_DELAY)
            print(f'  ⏳ 等待 {delay:.1f} 秒...')
            time.sleep(delay)
    
    return all_movies


def save_json(movies, filename=None):
    """存 JSON"""
    if not filename:
        filename = f'douban_top250_{datetime.now():%Y%m%d_%H%M%S}.json'
    
    with open(filename, 'w', encoding='utf-8') as f:
        json.dump({
            'total': len(movies),
            'timestamp': datetime.now().isoformat(),
            'movies': movies,
        }, f, ensure_ascii=False, indent=2)
    
    print(f'📄 数据已保存: {filename}')
    return filename


def download_posters(movies):
    """下海报"""
    os.makedirs(POSTER_DIR, exist_ok=True)
    
    for movie in movies:
        poster_url = movie['poster_url']
        safe_title = re.sub(r'[\\/*?:"<>|]', '', movie['title']).strip()
        filename = f"{movie['id']}_{safe_title}.jpg"
        filepath = os.path.join(POSTER_DIR, filename)
        
        if os.path.exists(filepath):
            continue
        
        try:
            resp = requests.get(poster_url, headers={
                **HEADERS,
                'Referer': 'https://movie.douban.com/'
            }, timeout=10)
            
            if resp.status_code == 200:
                with open(filepath, 'wb') as f:
                    f.write(resp.content)
                print(f'  🖼️ 下载: {filename}')
            else:
                print(f'  ⚠️ 下载失败: {filename} (HTTP {resp.status_code})')
            
            time.sleep(random.uniform(0.5, 1))
        except Exception as e:
            print(f'  ⚠️ 下载异常: {filename} - {e}')


# === 主程序入口 ===
if __name__ == '__main__':
    # 配置：先爬 1 页（25 条）试水
    PAGES = 1
    
    print(f'🎬 豆瓣 Top250 爬虫启动')
    print(f'📊 计划爬取 {PAGES} 页')
    print('---')
    
    # 1. 爬取数据
    movies = scrape_top250(PAGES)
    print(f'\n✅ 共获取 {len(movies)} 部电影')
    
    if not movies:
        print('❌ 没有获取到任何数据，请检查网络或豆瓣是否可访问')
        exit()
    
    # 2. 保存 JSON
    json_file = save_json(movies)
    
    # 3. 下载海报
    print('\n🖼️ 开始下载海报...')
    download_posters(movies)
    
    print('\n🎉 全部完成!')
    print(f'   JSON 数据: {json_file}')
    print(f'   海报目录: {POSTER_DIR}/')
```

**验证点**：
- ✅ 运行 `python scraper.py` 全程无报错
- ✅ JSON 文件生成，打开能看到完整数据
- ✅ 海报图片下载到 `posters/` 目录

---

### Step 10（扩展）：对接项目

这部分是"学到能用就行"的目标终点，把爬到的数据用起来。

两种对接方式：

**方式 A — 手动导入（推荐初学）**
1. 把 JSON 文件放到项目某个位置
2. 后端写一个 API 端点 `/api/admin/movies/import`，接收 JSON 批量创建电影
3. 前端加一个"导入数据"按钮

**方式 B — Python 直写 SQLite**
1. Python 直接连接项目的 `movie-system.db`
2. 将爬取数据 INSERT 到 movie 表
3. 需要先确保后端把 Movie 实体和对应表建好

**建议**：等后续实现模块 4（电影浏览）和模块 5（电影管理）时再做数据对接，届时我会出具体的导入方案。

---

## 常见问题

### Q1：豆瓣返回 418/403？
```
User-Agent 没设置或设置不正确
→ 检查 HEADERS 配置，用你浏览器实际的 User-Agent（打开 Chrome 开发者工具 → Network → 随便点个请求看 Request Headers）
```

### Q2：爬了几页后被封 IP？
```
请求太快了
→ 增大 REQUEST_DELAY 到 (3, 5) 秒
→ 换个 IP（重启路由器 / 用代理）
```

### Q3：海报下载下来打不开？
```
图片可能豆瓣做了防盗链
→ 下载请求加上 Referer: https://movie.douban.com/
→ 或者用浏览器打开海报 URL 手动确认图片是否有效
```

### Q4：爬取的数据和页面显示的不一样？
```
豆瓣可能改版了 HTML 结构
→ 用浏览器打开 F12 → Elements 面板，查看最新的 HTML 结构
→ 调整 BeautifulSoup 选择器
```

---

## 学习路线图

```
Step 1  →  发请求拿 HTML          ── 5 分钟 ✅
Step 2  →  BeautifulSoup 解析     ── 5 分钟 ✅
Step 3  →  提取单条数据            ── 10 分钟 ✅
Step 4  →  批量提取 + 结构化       ── 10 分钟 ✅
Step 5  →  解析导演/演员/简介      ── 15 分钟 ✅
Step 6  →  分页爬取               ── 10 分钟 ✅
Step 7  →  存 JSON                ── 5 分钟 ✅
Step 8  →  下载海报图片            ── 10 分钟 ✅
Step 9  →  整合为完整脚本          ── 10 分钟 ✅
Step 10 →  对接项目（后续做）      ── 到时候再说
                                    ————————
              总计学习时间         ~ 1.5 小时
```

## 学习要点速查

| 概念 | 说明 |
|------|------|
| `requests.get(url, headers)` | 发 HTTP GET 请求，headers 伪装浏览器 |
| `BeautifulSoup(html, 'lxml')` | 解析 HTML，生成可搜索的 DOM 树 |
| `.select_one('CSS选择器')` | 找第一个匹配元素 |
| `.select('CSS选择器')` | 找所有匹配元素，返回列表 |
| `.text` | 取元素的文本内容 |
| `['src']` | 取元素的属性值（类似字典取值） |
| `re.search(pattern, text)` | 正则搜索，从文本中提取特定模式 |
| `time.sleep(秒)` | 暂停执行，控制请求频率 |
| `random.uniform(a, b)` | 生成 a~b 之间的随机小数（防反爬检测） |

## 成功标准

- [ ] 运行 `python scraper.py` 爬取 1 页（25条）数据成功
- [ ] 生成的 JSON 文件包含电影标题、评分、导演、演员、年份等信息
- [ ] 海报图片成功下载到本地并可以正常打开
- [ ] 理解每行代码的作用（代码中的注释已经说明了"为什么"）
- [ ] 能够独立调整代码爬取更多页面（修改 `PAGES` 变量）
