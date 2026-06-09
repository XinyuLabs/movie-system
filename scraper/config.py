"""项目全局配置：URL、路径、爬取行为参数

所有可调参数集中在此，方便统一修改。
"""
import os


# ==================== 目标地址 ====================
BASE_URL: str = 'https://movie.douban.com/top250'
"""豆瓣 Top250 列表页入口"""


# ==================== Playwright 浏览器配置 ====================
BROWSER_CHANNEL: str = 'msedge'
"""浏览器通道：'msedge' (Edge) | 'chrome' (Chrome) | None (Chromium)"""

HEADLESS: bool = False
"""是否无头模式：True=后台运行 | False=显示浏览器窗口"""

USER_DATA_DIR: str | None = None
"""浏览器用户数据目录路径。
设置后复用你的登录态，不需要手动传 Cookie。
设为 None 则每次启动全新临时环境。
例: C:\\Users\\ASUS\\AppData\\Local\\Microsoft\\Edge\\User Data
"""

SLOW_MO: int = 50
"""操作间延迟（毫秒），放慢速度让豆瓣不那么容易封"""


# ==================== 爬取行为 ====================
MAX_PAGES: int = 10
"""最大翻页数（250 部 / 25 每页 = 10）"""

ITEMS_PER_PAGE: int = 25
"""每页固定 25 部电影"""

PAGE_LOAD_TIMEOUT: int = 60000
"""页面加载超时（毫秒），豆瓣反爬可能会延长加载时间"""

NAVIGATE_WAIT: str = 'domcontentloaded'
"""等待页面加载完成的策略：
- 'load'       -> 只等 DOM 加载
- 'domcontentloaded' -> DOM 解析完即可（推荐，防 networkidle 死等）
- 'networkidle' -> 等网络请求基本空闲（最稳但最慢，易超时）
"""

MIN_DELAY: float = 0.5
"""两次请求之间的最小间隔（秒）"""

MAX_DELAY: float = 1.5
"""两次请求之间的最大间隔（秒）"""


# ==================== 海报下载（复用 requests） ====================
POSTER_HEADERS: dict = {
    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) '
                    'AppleWebKit/537.36 (KHTML, like Gecko) '
                    'Chrome/125.0.0.0 Safari/537.36',
    'Referer': 'https://movie.douban.com/',
}
"""海报 CDN 要求的请求头"""

POSTER_TIMEOUT: int = 15
"""海报下载超时（秒）"""


# ==================== 输出路径 ====================
BASE_DIR: str = os.path.dirname(os.path.abspath(__file__))
"""当前文件所在目录"""

DATA_DIR: str = os.path.join(BASE_DIR, 'output', 'data')
"""JSON 数据输出目录"""

POSTER_DIR: str = os.path.join(BASE_DIR, 'output', 'posters')
"""海报图片输出目录"""

RESUME_FILE: str = os.path.join(DATA_DIR, 'movies.json')
"""断点续爬的存档文件路径"""
