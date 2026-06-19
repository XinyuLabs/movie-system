<template>
	<div class="movie-manage">
		<div class="page-header">
			<h2>电影管理</h2>
			<el-button type="primary" @click="openDialog()">新增电影</el-button>
		</div>

		<el-table :data="list" border stripe v-loading="loading">
			<el-table-column label="海报" width="80" align="center">
				<template #default="{ row }">
					<el-image
						:src="row.posterUrl"
						style="height: 60px; width: auto"
						fit="cover"
						v-if="row.posterUrl"
					/>
					<span v-else style="color: #999">无</span>
				</template>
			</el-table-column>
			<el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
			<el-table-column prop="year" label="年份" width="70" />
			<el-table-column prop="directors" label="导演" min-width="140" show-overflow-tooltip />
			<el-table-column prop="genres" label="类型" min-width="140" show-overflow-tooltip />
			<el-table-column prop="rating" label="评分" width="80" align="center">
				<template #default="{ row }">
					<span>{{ row.rating ?? "-" }}</span>
				</template>
			</el-table-column>
			<el-table-column prop="status" label="状态" width="110" align="center">
				<template #default="{ row }">
					<el-tag :type="statusTagType(row.status)" size="small">
						{{ statusLabel(row.status) }}
					</el-tag>
				</template>
			</el-table-column>
			<el-table-column prop="runtime" label="片长(分钟)" width="100" />
			<el-table-column label="操作" width="150" fixed="right">
				<template #default="{ row }">
					<el-button size="small" @click="openDialog(row)">编辑</el-button>
					<el-button size="small" type="danger" @click="handleDelete(row.id!)">
						删除
					</el-button>
				</template>
			</el-table-column>
		</el-table>

		<el-dialog
			v-model="dialogVisible"
			:title="isEdit ? '编辑电影' : '新增电影'"
			width="700px"
		>
			<el-form :model="form" label-width="100px">
				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="标题" required>
							<el-input v-model="form.title" placeholder="电影标题" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="年份">
							<el-input-number v-model="form.year" :min="1900" :max="2099" :step="1" />
						</el-form-item>
					</el-col>
				</el-row>

				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="导演">
							<el-input v-model="form.directors" placeholder="导演姓名" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="类型">
							<el-input v-model="form.genres" placeholder="如 剧情/动作" />
						</el-form-item>
					</el-col>
				</el-row>

				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="演员">
							<el-input v-model="form.actors" placeholder="主演姓名" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="地区">
							<el-input v-model="form.region" placeholder="如 中国大陆" />
						</el-form-item>
					</el-col>
				</el-row>

				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="语言">
							<el-input v-model="form.language" placeholder="如 汉语普通话" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="上映日期">
							<el-input v-model="form.releaseDate" placeholder="如 2025-01-01" />
						</el-form-item>
					</el-col>
				</el-row>

				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="片长(分钟)">
							<el-input-number v-model="form.runtime" :min="1" :max="999" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="评分">
							<el-input-number
								v-model="form.rating"
								:min="0"
								:max="10"
								:step="0.1"
								:precision="1"
							/>
						</el-form-item>
					</el-col>
				</el-row>

				<el-row :gutter="20">
					<el-col :span="12">
						<el-form-item label="又名">
							<el-input v-model="form.aka" placeholder="别名" />
						</el-form-item>
					</el-col>
					<el-col :span="12">
						<el-form-item label="状态" v-if="isEdit">
							<el-select v-model="form.status" placeholder="选择状态">
								<el-option label="即将上映" value="COMING_SOON" />
								<el-option label="上映中" value="SHOWING" />
								<el-option label="已结束" value="ENDED" />
							</el-select>
						</el-form-item>
					</el-col>
				</el-row>

				<el-form-item label="海报">
					<div style="display: flex; gap: 8px; width: 100%; align-items: flex-start">
						<div style="flex: 1; display: flex; flex-direction: column; gap: 8px">
							<el-input v-model="form.posterUrl" placeholder="输入海报URL，或选择本地图片上传" />
							<div style="display: flex; gap: 8px; align-items: center">
								<el-button size="default" type="primary" @click="triggerFileInput">选择图片</el-button>
								<span v-if="pendingFileName" style="font-size: 13px; color: var(--text-secondary)">
									已选择: {{ pendingFileName }}
								</span>
							</div>
						</div>
						<div v-if="previewUrl" style="width: 100px; height: 140px; flex-shrink: 0; border-radius: 4px; overflow: hidden; border: 1px solid var(--border-color)">
							<img :src="previewUrl" style="width: 100%; height: 100%; object-fit: cover" />
						</div>
					</div>
					<input
						ref="fileInputRef"
						type="file"
						accept="image/jpeg,image/png,image/webp"
						style="display: none"
						@change="onFileSelected"
					/>
				</el-form-item>

				<el-form-item label="简介">
					<el-input
						v-model="form.summary"
						type="textarea"
						:rows="4"
						placeholder="电影简介"
					/>
				</el-form-item>
			</el-form>

			<template #footer>
				<el-button @click="dialogVisible = false">取消</el-button>
				<el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
			</template>
		</el-dialog>
	</div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { getMovieList, createMovie, updateMovie, deleteMovie } from "@/api/admin/movie";
import type { MovieData } from "@/api/admin/movie";
import request from "@/api/request";

const list = ref<MovieData[]>([]);
const loading = ref(false);
const dialogVisible = ref(false);
const saving = ref(false);
const isEdit = ref(false);
const editId = ref<number | null>(null);

const form = ref<MovieData>({
	title: "",
	year: undefined,
	directors: "",
	actors: "",
	genres: "",
	region: "",
	language: "",
	releaseDate: "",
	runtime: undefined,
	aka: "",
	rating: undefined,
	summary: "",
	posterUrl: "",
	status: "COMING_SOON",
});

// ── 海报文件上传（延迟到保存时执行） ──
const fileInputRef = ref<HTMLInputElement>();
const pendingUploadFile = ref<File | null>(null);
const pendingFileName = ref("");
const previewUrl = ref("");

function triggerFileInput() {
	fileInputRef.value?.click();
}

function onFileSelected(e: Event) {
	const input = e.target as HTMLInputElement;
	const file = input.files?.[0];
	if (!file) return;

	const isImage = ["image/jpeg", "image/png", "image/webp"].includes(file.type);
	if (!isImage) {
		ElMessage.error("仅支持 JPG/PNG/WebP 格式");
		return;
	}
	if (file.size > 5 * 1024 * 1024) {
		ElMessage.error("图片不能超过 5MB");
		return;
	}

	pendingUploadFile.value = file;
	pendingFileName.value = file.name;

	// 本地预览
	if (previewUrl.value) URL.revokeObjectURL(previewUrl.value);
	previewUrl.value = URL.createObjectURL(file);
}

async function uploadPendingFile(): Promise<string | null> {
	const file = pendingUploadFile.value;
	if (!file) return null;

	const formData = new FormData();
	formData.append("file", file);
	const res = await request.post("/admin/posters/upload", formData, {
		headers: { "Content-Type": "multipart/form-data" },
	});
	const url = res.data.data as string;
	pendingUploadFile.value = null;
	pendingFileName.value = "";
	return url;
}

function statusTagType(status?: string): "success" | "warning" | "info" {
	switch (status) {
		case "SHOWING":
			return "success";
		case "COMING_SOON":
			return "warning";
		case "ENDED":
			return "info";
		default:
			return "info";
	}
}

function statusLabel(status?: string): string {
	switch (status) {
		case "SHOWING":
			return "上映中";
		case "COMING_SOON":
			return "即将上映";
		case "ENDED":
			return "已结束";
		default:
			return status ?? "未知";
	}
}

async function fetchList() {
	loading.value = true;
	try {
		const res = await getMovieList();
		list.value = res.data.data || [];
	} catch {
		// ElMessage 已在拦截器中处理
	} finally {
		loading.value = false;
	}
}

function openDialog(row?: MovieData) {
	// 清除文件上传状态
	pendingUploadFile.value = null;
	pendingFileName.value = "";
	if (previewUrl.value) {
		URL.revokeObjectURL(previewUrl.value);
		previewUrl.value = "";
	}
	if (fileInputRef.value) fileInputRef.value.value = "";

	if (row) {
		isEdit.value = true;
		editId.value = row.id!;
		form.value = {
			title: row.title,
			year: row.year,
			directors: row.directors || "",
			actors: row.actors || "",
			genres: row.genres || "",
			region: row.region || "",
			language: row.language || "",
			releaseDate: row.releaseDate || "",
			runtime: row.runtime,
			aka: row.aka || "",
			rating: row.rating,
			summary: row.summary || "",
			posterUrl: row.posterUrl || "",
			status: row.status || "COMING_SOON",
		};
	} else {
		isEdit.value = false;
		editId.value = null;
		form.value = {
			title: "",
			year: undefined,
			directors: "",
			actors: "",
			genres: "",
			region: "",
			language: "",
			releaseDate: "",
			runtime: undefined,
			aka: "",
			rating: undefined,
			summary: "",
			posterUrl: "",
			status: "COMING_SOON",
		};
	}
	dialogVisible.value = true;
}

async function handleSave() {
	if (!form.value.title.trim()) {
		ElMessage.warning("请输入电影标题");
		return;
	}

	saving.value = true;
	try {
		// 先上传海报（如果有新选的文件），再保存电影
		const uploadedUrl = await uploadPendingFile();
		if (uploadedUrl) {
			form.value.posterUrl = uploadedUrl;
		}

		if (isEdit.value && editId.value !== null) {
			await updateMovie(editId.value, form.value);
			ElMessage.success("更新成功");
		} else {
			await createMovie(form.value);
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
		await ElMessageBox.confirm("确定删除该电影？", "确认删除", {
			type: "warning",
		});
		await deleteMovie(id);
		ElMessage.success("删除成功");
		await fetchList();
	} catch {
		// 取消或失败都不处理
	}
}

onMounted(fetchList);
</script>

<style scoped>
.movie-manage {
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
