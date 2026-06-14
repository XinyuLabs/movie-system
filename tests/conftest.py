"""Shared fixtures for admin E2E tests."""

import pytest
from playwright.sync_api import Page, BrowserContext, Playwright

# ── 基础配置 ────────────────────────────────────────
BASE_URL = "http://localhost:5173"
ADMIN_USERNAME = "admin"
ADMIN_PASSWORD = "123456"


@pytest.fixture(scope="session")
def browser(playwright: Playwright):
    """启动 Edge 浏览器（复用系统安装的 Edge）。"""
    browser = playwright.chromium.launch(
        channel="msedge",  # 使用系统 Edge
        headless=False,    # 有头模式，可以看到操作过程
        slow_mo=300,       # 每次操作后停顿 300ms，便于观察
    )
    yield browser
    browser.close()


@pytest.fixture(scope="function")
def context(browser):
    """每个测试函数一个独立上下文（隔离 cookie/缓存）。"""
    ctx = browser.new_context(
        viewport={"width": 1440, "height": 900},
        locale="zh-CN",
    )
    yield ctx
    ctx.close()


@pytest.fixture(scope="function")
def page(context: BrowserContext) -> Page:
    """每个测试函数一个新页面。"""
    return context.new_page()


@pytest.fixture(scope="function")
def admin_page(page: Page) -> Page:
    """已登录管理后台的页面。

    执行步骤：
    1. 访问登录页
    2. 输入 admin / 123456
    3. 等待跳转到管理后台首页
    """
    page.goto(f"{BASE_URL}/login")
    page.wait_for_selector('input[placeholder="用户名"]')
    page.fill('input[placeholder="用户名"]', ADMIN_USERNAME)
    page.fill('input[placeholder="密码"]', ADMIN_PASSWORD)
    page.click('button:has-text("登录")')
    page.wait_for_url("**/admin/**", timeout=10000)
    return page
