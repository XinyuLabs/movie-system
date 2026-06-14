<template>
	<div class="hall-manage">
		<div class="page-header">
			<h2>影厅管理</h2>
			<el-button type="primary" @click="openDialog()">新增影厅</el-button>
		</div>

		<el-table :data="list" border stripe v-loading="loading">
			<el-table-column prop="id" label="ID" width="60" />
			<el-table-column prop="name" label="影厅名称" min-width="170" />
			<el-table-column prop="rows" label="行数" width="70" />
			<el-table-column prop="cols" label="列数" width="70" />
			<el-table-column prop="status" label="状态" width="90">
				<template #default="{ row }">
					<el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
						{{ row.status === "ENABLED" ? "启用" : "禁用" }}
					</el-tag>
				</template>
			</el-table-column>
			<el-table-column prop="createTime" label="创建时间" width="200" />
			<el-table-column label="操作" width="160" fixed="right">
				<template #default="{ row }">
					<el-button size="small" @click="openDialog(row)">编辑</el-button>
					<el-button size="small" type="danger" @click="handleDelete(row.id)"
						>删除</el-button
					>
				</template>
			</el-table-column>
		</el-table>

		<el-dialog
			v-model="dialogVisible"
			:title="isEdit ? '编辑影厅' : '新增影厅'"
			width="400px"
		>
			<el-form :model="form" label-width="80px">
				<el-form-item label="影厅名称" required>
					<el-input v-model="form.name" placeholder="如 1号厅 / IMAX厅" />
				</el-form-item>
				<el-form-item label="行数" required>
					<el-input-number v-model="form.rows" :min="1" :max="50" />
				</el-form-item>
				<el-form-item label="列数" required>
					<el-input-number v-model="form.cols" :min="1" :max="50" />
				</el-form-item>
				<el-form-item label="状态" v-if="isEdit">
					<el-select v-model="form.status">
						<el-option label="启用" value="ENABLED" />
						<el-option label="禁用" value="DISABLED" />
					</el-select>
				</el-form-item>
			</el-form>
			<template #footer>
				<el-button @click="dialogVisible = false">取消</el-button>
				<el-button type="primary" @click="handleSave" :loading="saving"
					>保存</el-button
				>
			</template>
		</el-dialog>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
	getHallList,
	createHall,
	updateHall,
	deleteHall,
} from "@/api/admin/hall";
import type { HallData } from "@/api/admin/hall";

const list = ref<HallData[]>([]);
const loading = ref(false);
const dialogVisible = ref(false);
const saving = ref(false);
const isEdit = ref(false);
const editId = ref<number | null>(null);

const form = ref({
	name: "",
	rows: 8,
	cols: 10,
	status: "ENABLED",
});

async function fetchList() {
	loading.value = true;
	try {
		const res = await getHallList();
		list.value = res.data.data || [];
	} catch {
		// ElMessage 已在拦截器中处理
	} finally {
		loading.value = false;
	}
}

function openDialog(row?: HallData) {
	if (row) {
		isEdit.value = true;
		editId.value = row.id!;
		form.value = {
			name: row.name,
			rows: row.rows,
			cols: row.cols,
			status: row.status || "ENABLED",
		};
	} else {
		isEdit.value = false;
		editId.value = null;
		form.value = { name: "", rows: 8, cols: 10, status: "ENABLED" };
	}
	dialogVisible.value = true;
}

async function handleSave() {
	if (!form.value.name.trim()) {
		ElMessage.warning("请输入影厅名称");
		return;
	}

	saving.value = true;
	try {
		if (isEdit.value && editId.value !== null) {
			await updateHall(editId.value, form.value);
			ElMessage.success("更新成功");
		} else {
			await createHall({
				name: form.value.name,
				rows: form.value.rows,
				cols: form.value.cols,
			});
			ElMessage.success("创建成功");
		}
		dialogVisible.value = false;
		await fetchList();
	} catch {
		// ElMessage 已在拦截器中处理
	} finally {
		saving.value = false;
	}
}

async function handleDelete(id: number) {
	try {
		await ElMessageBox.confirm("确定删除该影厅？", "确认删除", {
			type: "warning",
		});
		await deleteHall(id);
		ElMessage.success("删除成功");
		await fetchList();
	} catch {
		// 取消或失败都不处理
	}
}

onMounted(fetchList);
</script>

<style scoped>
.hall-manage {
	padding: 20px;
}

.page-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-bottom: 20px;

	h2 {
		font-size: 20px;
		font-weight: 600;
	}
}
</style>
