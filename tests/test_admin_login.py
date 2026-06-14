"""管理员登录测试。"""

from playwright.sync_api import Page, expect
from conftest import BASE_URL, ADMIN_USERNAME, ADMIN_PASSWORD


def test_login_success(page: Page):
    """正常登录 → 跳转管理后台，侧边栏可见。"""
    page.goto(f"{BASE_URL}/login")
    page.fill('input[placeholder="用户名"]', ADMIN_USERNAME)
    page.fill('input[placeholder="密码"]', ADMIN_PASSWORD)
    page.click('button:has-text("登录")')

    # 验证跳转到 admin 页面，侧边栏显示了
    page.wait_for_url("**/admin/**", timeout=10000)
    sidebar = page.locator(".admin-sidebar")
    expect(sidebar).to_be_visible()


def test_login_wrong_password(page: Page):
    """错误密码 → 停留在登录页，有错误提示。"""
    page.goto(f"{BASE_URL}/login")
    page.fill('input[placeholder="用户名"]', ADMIN_USERNAME)
    page.fill('input[placeholder="密码"]', "wrongpass")
    page.click('button:has-text("登录")')

    # 应该还留在登录页（URL 仍是 /login 或无跳转）
    page.wait_for_timeout(2000)
    assert "/admin" not in page.url, "密码错误不应跳转到管理后台"


def test_logout_from_sidebar(page: Page):
    """侧边栏左下角退出按钮 → 登出后回到登录页。"""
    # 先登录
    page.goto(f"{BASE_URL}/login")
    page.fill('input[placeholder="用户名"]', ADMIN_USERNAME)
    page.fill('input[placeholder="密码"]', ADMIN_PASSWORD)
    page.click('button:has-text("登录")')
    page.wait_for_url("**/admin/**", timeout=10000)

    # 点退出按钮
    logout_btn = page.locator(".logout-btn")
    expect(logout_btn).to_be_visible()
    logout_btn.click()

    # 验证回到登录页
    page.wait_for_url("**/login*", timeout=10000)
