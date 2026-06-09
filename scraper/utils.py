"""工具函数：JSON 文件读写等轻量操作

从 storage.py 迁移而来，与 downloader.py 合并后的精简层。
"""
import json
import os
from typing import Any


def save_json(data: list[dict], filepath: str, indent: int = 2) -> None:
    """将电影数据列表写入 JSON 文件

    自动创建父目录，UTF-8 编码，保留中文。

    参数:
        data:     电影字典列表
        filepath: 输出文件路径
        indent:   JSON 缩进空格数（默认 2）
    """
    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=indent)


def load_json(filepath: str) -> list[dict]:
    """从 JSON 文件读取电影数据

    用于断点续爬：读取已爬取的数据，跳过已爬的 douban_id。

    参数:
        filepath: JSON 文件路径

    返回:
        电影字典列表（文件不存在时返回空列表）
    """
    if not os.path.exists(filepath):
        return []
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            return list(json.load(f))
    except (json.JSONDecodeError, FileNotFoundError):
        return []


def append_movie(movie: dict[str, Any], filepath: str) -> None:
    """向 JSON 文件追加一条电影数据

    读取已有列表 → 追加 → 全量写回。
    适合流式写入，每爬完一部就存。

    参数:
        movie:   单部电影字典
        filepath: JSON 文件路径
    """
    data = load_json(filepath)
    data.append(movie)
    save_json(data, filepath)


def extract_existing_ids(filepath: str) -> set[str]:
    """从已有存档中提取已爬取的 douban_id 集合

    用于断点续爬时快速判断哪些电影已经爬过。

    参数:
        filepath: JSON 文件路径

    返回:
        set[str]: 已爬取的 douban_id 集合
    """
    data = load_json(filepath)
    return {m.get('douban_id', '') for m in data if m.get('douban_id')}
