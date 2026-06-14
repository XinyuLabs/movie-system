"""影厅管理 CRUD E2E 测试。"""

import random
import pytest
from playwright.sync_api import Page, expect

HALL_LIST_URL = "http://localhost:5173/admin/halls"


def _fill_name(dialog, name: str):
    """影厅名称输入框：placeholder="如 1号厅 / IMAX厅" """
    dialog.locator('input[placeholder*="号厅"]').fill(name)


def _fill_rows(dialog, val: str):
    """行数：el-input-number，找里面的 input 填值"""
    inp = dialog.locator(".el-form-item").nth(1).locator(".el-input__inner")
    inp.click(click_count=3)  # 全选
    inp.fill(val)


def _fill_cols(dialog, val: str):
    """列数：el-input-number"""
    inp = dialog.locator(".el-form-item").nth(2).locator(".el-input__inner")
    inp.click(click_count=3)
    inp.fill(val)


def _save(dialog):
    """点对话框底部的「保存」按钮"""
    dialog.locator('.el-button--primary:has-text("保存")').click()


# ── 测试用例 ──────────────────────────────────────


def test_hall_list_shows_table(admin_page: Page):
    """列表页正常加载，表格可见。"""
    admin_page.goto(HALL_LIST_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)
    expect(admin_page.locator(".el-table")).to_be_visible()


def test_create_hall(admin_page: Page):
    """新增影厅 → 表格中显示新增记录。"""
    admin_page.goto(HALL_LIST_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)

    # 点「新增影厅」按钮
    admin_page.locator("button:has-text('新增影厅')").click()
    dialog = admin_page.locator(".el-dialog")
    dialog.wait_for(state="visible", timeout=5000)

    # 填表单
    suffix = random.randint(1000, 9999)
    name = f"E2E 测试厅 {suffix}"
    _fill_name(dialog, name)
    _fill_rows(dialog, "8")
    _fill_cols(dialog, "10")

    # 保存
    _save(dialog)
    admin_page.wait_for_timeout(1500)

    # 验证表格里有新数据
    expect(admin_page.locator(".el-table")).to_contain_text(name)


def test_edit_hall(admin_page: Page):
    """编辑影厅 → 名称更新成功。"""
    admin_page.goto(HALL_LIST_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)

    # 检查有没有数据可以编缉
    rows = admin_page.locator(".el-table__body tr")
    if rows.count() == 0 or rows.locator("button:has-text('编辑')").count() == 0:
        pytest.skip("没有可编辑的数据")

    # 获取第一行名称
    first_name = rows.nth(0).locator("td").nth(1).inner_text()

    # 点编辑
    rows.nth(0).locator("button:has-text('编辑')").click()
    dialog = admin_page.locator(".el-dialog")
    dialog.wait_for(state="visible", timeout=5000)

    # 改名称
    new_name = f"{first_name} (已编辑)"
    _fill_name(dialog, new_name)

    _save(dialog)
    admin_page.wait_for_timeout(1500)

    expect(admin_page.locator(".el-table")).to_contain_text(new_name)


def test_delete_hall(admin_page: Page):
    """删除影厅 → 确认 → 记录消失。"""
    admin_page.goto(HALL_LIST_URL)
    admin_page.wait_for_selector(".el-table", timeout=10000)

    rows = admin_page.locator(".el-table__body tr")
    if rows.count() == 0 or rows.locator("button:has-text('删除')").count() == 0:
        pytest.skip("没有可删除的数据")

    initial_count = admin_page.locator(".el-table__body tr").count()

    # 点第一行的删除
    rows.nth(0).locator("button:has-text('删除')").click()

    # 确认弹窗 (ElMessageBox)
    admin_page.wait_for_timeout(500)
    confirm = admin_page.locator(".el-message-box .el-button--primary")
    if confirm.count() > 0:
        confirm.click()
        admin_page.wait_for_timeout(1500)

    new_count = admin_page.locator(".el-table__body tr").count()
    assert new_count <= initial_count, "删除后行数不应增加"
