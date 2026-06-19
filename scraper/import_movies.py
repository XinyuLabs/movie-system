"""将爬取的电影数据写入后端的 SQLite 数据库

处理流程：
  1. 读取 scraper/output/data/movies.json（爬虫输出的电影数据）
  2. 将海报文件从 scraper/output/posters/ 复制到 backend/posters/
  3. 用 UUID 重命名海报，poster_url 存 /posters/{uuid}.jpg
  4. 逐条插入 movie 表（跳过已存在的记录）

注意：爬虫来源的海报也使用 UUID 命名，与管理员后台上传一致。
"""
import json
import sqlite3
import os
import shutil
import uuid

# 后端 SQLite 文件路径（相对于项目根目录）
DB_PATH = os.path.join(os.path.dirname(__file__), '..', 'backend', 'movie-system.db')
# 爬虫输出的 JSON 数据
JSON_PATH = os.path.join(os.path.dirname(__file__), 'output', 'data', 'movies.json')
# 爬虫下载的原始海报目录
SCRAPER_POSTER_DIR = os.path.join(os.path.dirname(__file__), 'output', 'posters')
# 后端统一海报目录
BACKEND_POSTER_DIR = os.path.join(os.path.dirname(__file__), '..', 'backend', 'posters')


def import_movies():
    """读取 movies.json 写入 movie 表，海报导入统一目录"""
    # 1. 确保后端海报目录存在
    os.makedirs(BACKEND_POSTER_DIR, exist_ok=True)

    # 2. 连接数据库
    conn = sqlite3.connect(DB_PATH)
    cursor = conn.cursor()

    # 3. 读取 JSON
    with open(JSON_PATH, 'r', encoding='utf-8') as f:
        movies = json.load(f)

    print(f"读取到 {len(movies)} 条电影数据")

    # 4. 逐条插入（先检查是否已存在）
    count = 0
    poster_copied = 0
    for movie in movies:
        douban_id = movie.get('douban_id', '')

        # 用标题+年份检查是否已存在
        cursor.execute("SELECT id FROM movie WHERE title = ? AND year = ?",
                        (movie['title'], movie['year']))
        if cursor.fetchone():
            continue

        # 复制海报文件到统一目录（UUID 命名，与后台上传一致）
        local_poster_url = ''
        if douban_id:
            src = os.path.join(SCRAPER_POSTER_DIR, f'{douban_id}.jpg')
            if os.path.isfile(src):
                poster_uuid = str(uuid.uuid4())
                filename = poster_uuid + '.jpg'
                dst = os.path.join(BACKEND_POSTER_DIR, filename)
                shutil.copy2(src, dst)
                local_poster_url = f'/posters/{filename}'
                poster_copied += 1

        # 插入
        cursor.execute("""
            INSERT INTO movie (title, year, directors, actors, genres, region, language,
                                release_date, runtime, aka, rating, votes, summary, poster_url,
                                status, create_time, update_time)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'SHOWING', datetime('now'), datetime('now'))
        """, (
            movie['title'],
            movie['year'],
            json.dumps(movie['directors'], ensure_ascii=False),  # 列表转 JSON 字符串
            json.dumps(movie['actors'], ensure_ascii=False),
            ','.join(movie['genres']),  # 列表转逗号分隔
            movie.get('region', ''),
            movie.get('language', ''),
            movie.get('release_date', ''),
            movie.get('runtime', ''),
            movie.get('aka', ''),
            movie['rating'],
            movie['votes'],
            movie.get('summary', ''),
            local_poster_url,  # 本地路径 /posters/{id}.jpg
        ))
        count += 1

    conn.commit()
    conn.close()
    print(f"成功导入 {count} 条电影数据")
    if poster_copied > 0:
        print(f"同步 {poster_copied} 张海报到 {BACKEND_POSTER_DIR}")


if __name__ == '__main__':
    import_movies()