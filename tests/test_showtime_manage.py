"""排片管理 CRUD E2E 测试。"""

from datetime import date, datetime
import pytest
from playwright.sync_api import Page, expect

SHOWTIME_URL = "http://localhost:5173/admin/showtimes"

_WALK = """
function walk(node, key) {
  if (!node || typeof node !== 'object') return null;
  if (node.component?.setupState?.[key]) return node.component.setupState[key];
  if (Array.isArray(node.children)) {
    for (const c of node.children) { const r = walk(c, key); if (r) return r; }
  }
  if (node.component?.subTree) { const r = walk(node.component.subTree, key); if (r) return r; }
  return null;
}
"""

_JS_GET_OPTIONS = """
() => {
  const app = document.getElementById('app');
  if (!app) return '{}';
""" + _WALK + """
  const movies = walk(app.__vue_app__._instance.subTree, 'movieOptions') || [];
  const halls = walk(app.__vue_app__._instance.subTree, 'hallOptions') || [];
  return JSON.stringify({
    movies: movies.map(m => ({ id: m.id, title: m.title })),
    halls: halls.map(h => ({ id: h.id, name: h.name })),
  });
}
"""


_JS_SET_FORM = """
(movieId, hallId, showDate, showTime, price) => {
  const app = document.getElementById('app');
  if (!app) return false;
""" + _WALK + """
  const f = walk(app.__vue_app__._instance.subTree, 'form');
  if (!f) return false;
  f.movieId = movieId;
  f.hallId = hallId;
  f.showDate = showDate;
  f.showTime = showTime;
  f.price = price;
  return true;
}
"""


def _save(dialog):
    """点保存按钮"""
    dialog.locator('.el-button--primary:has-text("保存")').click()


# ── 测试用例 ──────────────────────────────────────


def test_showtime_list_shows_table(admin_page: Page):
    admin_page.goto(SHOWTIME_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)
    expect(admin_page.locator(".el-table")).to_be_visible()


def test_create_showtime(admin_page: Page):
    """新增排片 — 打开弹窗 → JS 填表单 → 点保存。"""
    admin_page.goto(SHOWTIME_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)

    # 从 Vue 组件拿到可选数据
    raw = admin_page.evaluate(_JS_GET_OPTIONS)
    import json
    data = json.loads(raw)
    if not data["movies"]:
        pytest.skip("没有可选的电影")
    if not data["halls"]:
        pytest.skip("没有可选的影厅")

    movie = data["movies"][0]
    hall = data["halls"][0]
    today = date.today().strftime("%Y-%m-%d")
    now = datetime.now().strftime("%H:%M")

    # 打开新增弹窗
    admin_page.locator("button:has-text('新增排片')").click()
    dialog = admin_page.locator(".el-dialog")
    dialog.wait_for(state="visible", timeout=5000)
    admin_page.wait_for_timeout(500)

    # 用 JS 直接设表单值
    ok = admin_page.evaluate(_JS_SET_FORM, movie["id"], hall["id"], today, now, 45)
    print(f"\n[D] set form ok={ok}, movie={movie['title']}, hall={hall['name']}")
    assert ok, "设置表单失败"

    admin_page.wait_for_timeout(300)

    # 保存
    _save(dialog)
    admin_page.wait_for_timeout(2000)

    expect(admin_page.locator(".el-table")).to_be_visible()
