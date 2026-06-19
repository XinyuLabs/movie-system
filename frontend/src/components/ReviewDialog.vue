<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    :title="existingReview ? '修改影评' : '写影评'"
    width="520px"
    destroy-on-close
  >
    <div v-if="movieTitle" class="review-movie-title">《{{ movieTitle }}》</div>
    <el-form label-position="top" @submit.prevent="handleSubmit">
      <el-form-item label="评分">
        <el-rate
          v-model="starValue"
          allow-half
          :max="5"
          show-score
          :score-template="scoreText"
          :colors="['#f7ba2a', '#f7ba2a', '#f7ba2a']"
          size="large"
        />
      </el-form-item>
      <el-form-item label="影评">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="说说你对这部电影的看法..."
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit" :loading="submitting">
          {{ existingReview ? '保存修改' : '提交' }}
        </el-button>
        <el-button @click="$emit('update:modelValue', false)">取消</el-button>
      </el-form-item>
    </el-form>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from "vue";
import { ElMessage } from "element-plus";
import { createReview } from "@/api/review";
import type { ReviewDTO } from "@/api/review";

const props = defineProps<{
  modelValue: boolean;
  movieId: number;
  movieTitle: string;
  existingReview?: ReviewDTO | null;
}>();

const emit = defineEmits<{
  "update:modelValue": [value: boolean];
  submitted: [];
}>();

const submitting = ref(false);
const form = ref({ rating: 0, content: "" });

// Reset form when opening
watch(() => props.modelValue, (val) => {
  if (val && props.existingReview) {
    form.value = { rating: props.existingReview.rating, content: props.existingReview.content };
  } else if (val) {
    form.value = { rating: 0, content: "" };
  }
});

const starValue = computed({
  get: () => form.value.rating / 2,
  set: (val: number) => { form.value.rating = Math.round(val * 2); },
});

const scoreText = computed(() => {
  return `${form.value.rating} 分`;
});

async function handleSubmit() {
  if (form.value.rating === 0) {
    ElMessage.warning("请选择评分");
    return;
  }
  if (!form.value.content.trim()) {
    ElMessage.warning("请填写影评内容");
    return;
  }
  submitting.value = true;
  try {
    await createReview(props.movieId, {
      rating: form.value.rating,
      content: form.value.content.trim(),
    });
    ElMessage.success(props.existingReview ? "影评已更新" : "影评发表成功");
    emit("submitted");
    emit("update:modelValue", false);
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || "操作失败");
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped>
.review-movie-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 16px;
  color: var(--text-primary);
}
</style>
