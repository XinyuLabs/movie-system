"""将爬取的电影数据写入后端的 SQLite 数据库"""
import json
import sqlite3
import os

# 后端 SQLite 文件路径（相对于项目根目录）
DB_PATH = os.path.join(os.path.dirname(__file__), '..', 'backend', 'movie-system.db')
# 爬虫输出的 JSON 数据
JSON_PATH = os.path.join(os.path.dirname(__file__), 'output', 'data', 'movies.json')


def import_movies():
    """读取 movies.json 写入 movie 表"""
    # 1. 连接数据库
    conn = sqlite3.connect(DB_PATH)
    cursor = conn.cursor()
    
    # 2. 读取 JSON
    with open(JSON_PATH, 'r', encoding='utf-8') as f:
        movies = json.load(f)
    
    print(f"读取到 {len(movies)} 条电影数据")
    
    # 3. 逐条插入（先检查是否已存在）
    count = 0
    for movie in movies:
        # 用标题+年份检查是否已存在
        cursor.execute("SELECT id FROM movie WHERE title = ? AND year = ?",
                        (movie['title'], movie['year']))
        if cursor.fetchone():
            continue
        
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
            movie.get('poster_url', ''),
        ))
        count += 1
    
    conn.commit()
    conn.close()
    print(f"成功导入 {count} 条电影数据")


if __name__ == '__main__':
    import_movies()