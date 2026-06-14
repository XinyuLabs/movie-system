<template>
	<div class="showtime-manage">
		<div class="page-header">
			<h2>排片管理</h2>
			<div class="header-right">
				<el-date-picker
					v-model="filterDate"
					type="date"
					placeholder="按日期筛选"
					value-format="YYYY-MM-DD"
					clearable
					@change="fetchList"
				/>
				<el-button type="primary" @click="openDialog()">新增排片</el-button>
			</div>
		</div>

		<el-table :data="list" border stripe v-loading="loading">
			<el-table-column prop="id" label="ID" width="60" />
			<el-table-column prop="movieTitle" label="电影名称" min-width="160" />
			<el-table-column prop="hallName" label="影厅" width="110" />
			<el-table-column prop="showDate" label="日期" width="110" />
			<el-table-column prop="showTime" label="时间" width="80" />
			<el-table-column prop="price" label="票价" width="80">
				<template #default="{ row }"> ¥{{ row.price }} </template>
			</el-table-column>
			<el-table-column prop="status" label="状态" width="90">
				<template #default="{ row }">
					<el-tag :type="statusType(row.status)">{{
						statusText(row.status)
					}}</el-tag>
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
			:title="isEdit ? '编辑排片' : '新增排片'"
			width="500px"
		>
			<el-form :model="form" label-width="80px">
				<el-form-item label="电影" required>
					<el-select
						v-model="form.movieId"
						placeholder="请选择电影"
						filterable
						style="width: 100%"
					>
						<el-option
							v-for="m in movieOptions"
							:key="m.id"
							:label="m.title"
							:value="m.id"
						/>
					</el-select>
				</el-form-item>
				<el-form-item label="影厅" required>
					<el-select
						v-model="form.hallId"
						placeholder="请选择影厅"
						style="width: 100%"
					>
						<el-option
							v-for="h in hallOptions"
							:key="h.id"
							:label="h.name"
							:value="h.id"
						/>
					</el-select>
				</el-form-item>
				<el-form-item label="日期" required>
					<el-date-picker
						v-model="form.showDate"
						type="date"
						placeholder="选择日期"
						value-format="YYYY-MM-DD"
						style="width: 100%"
					/>
				</el-form-item>
				<el-form-item label="时间" required>
					<el-time-picker
						v-model="form.showTime"
						placeholder="选择时间"
						format="HH:mm"
						value-format="HH:mm"
						style="width: 100%"
					/>
				</el-form-item>
				<el-form-item label="票价" required>
					<el-input-number
						v-model="form.price"
						:min="1"
						:precision="2"
						:step="5"
						style="width: 100%"
					/>
				</el-form-item>
				<el-form-item label="状态" v-if="isEdit">
					<el-select v-model="form.status" style="width: 100%">
						<el-option label="放映中" value="SHOWING" />
						<el-option label="已结束" value="ENDED" />
						<el-option label="已取消" value="CANCELLED" />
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
	getShowtimeList,
	createShowtime,
	updateShowtime,
	deleteShowtime,
} from "@/api/admin/showtime";
import { getHallList } from "@/api/admin/hall";
import { getMovies } from "@/api/movie";
import type { ShowtimeData } from "@/api/admin/showtime";
import type { HallData } from "@/api/admin/hall";
import type { Movie } from "@/types/movie";

const list = ref<ShowtimeData[]>([]);
const loading = ref(false);
const dialogVisible = ref(false);
const saving = ref(false);
const isEdit = ref(false);
const editId = ref<number | null>(null);
const filterDate = ref<string | null>(null);

const movieOptions = ref<Movie[]>([]);
const hallOptions = ref<HallData[]>([]);

const form = ref({
	movieId: null as number | null,
	hallId: null as number | null,
	showDate: "",
	showTime: "",
	price: 30,
	status: "SHOWING",
});

async function fetchList() {
	loading.value = true;
	try {
		const res = await getShowtimeList(filterDate.value || undefined);
		list.value = res.data.data || [];
	} catch {
		// ElMessage 已在拦截器中处理
	} finally {
		loading.value = false;
	}
}

async function loadOptions() {
	const [movieRes, hallRes] = await Promise.all([
		getMovies({ page: 1, pageSize: 999 }),
		getHallList(),
	]);
	movieOptions.value = movieRes.data.data?.list || [];
	hallOptions.value = hallRes.data.data || [];
}

function statusType(
	status?: string,
): "success" | "warning" | "info" | "danger" {
	const map: Record<string, "success" | "warning" | "info" | "danger"> = {
		SHOWING: "success",
		ENDED: "info",
		CANCELLED: "danger",
	};
	return map[status || ""] || "info";
}

function statusText(status?: string): string {
	const map: Record<string, string> = {
		SHOWING: "放映中",
		ENDED: "已结束",
		CANCELLED: "已取消",
	};
	return map[status || ""] || status || "";
}

function openDialog(row?: ShowtimeData) {
	if (row) {
		isEdit.value = true;
		editId.value = row.id!;
		form.value = {
			movieId: row.movieId,
			hallId: row.hallId,
			showDate: row.showDate,
			showTime: row.showTime,
			price: row.price,
			status: row.status || "SHOWING",
		};
	} else {
		isEdit.value = false;
		editId.value = null;
		form.value = {
			movieId: null,
			hallId: null,
			showDate: "",
			showTime: "",
			price: 30,
			status: "SHOWING",
		};
	}
	dialogVisible.value = true;
}

async function handleSave() {
	if (
		!form.value.movieId ||
		!form.value.hallId ||
		!form.value.showDate ||
		!form.value.showTime
	) {
		ElMessage.warning("请填写完整信息");
		return;
	}

	saving.value = true;
	try {
		if (isEdit.value && editId.value !== null) {
			await updateShowtime(editId.value, form.value as any);
			ElMessage.success("更新成功");
		} else {
			await createShowtime(form.value as any);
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
		await ElMessageBox.confirm("确定删除该排片？", "确认删除", {
			type: "warning",
		});
		await deleteShowtime(id);
		ElMessage.success("删除成功");
		await fetchList();
	} catch {
		// 取消或失败都不处理
	}
}

onMounted(() => {
	fetchList();
	loadOptions();
});
</script>

<style scoped>
.showtime-manage {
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

.header-right {
	display: flex;
	align-items: center;
	gap: 12px;
}
</style>
