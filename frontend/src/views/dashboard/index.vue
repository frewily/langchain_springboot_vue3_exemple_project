<template>
  <div class="dashboard-container">
    <!-- 欢迎卡片 -->
    <el-card class="welcome-card">
      <div class="welcome-content">
        <el-avatar :size="64" :src="userStore.userInfo?.avatar" />
        <div class="welcome-text">
          <h2>{{ greeting }}，{{ userStore.userInfo?.nickname || 'Admin' }}！</h2>
          <p>欢迎使用后台管理系统</p>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})
</script>

<style lang="scss" scoped>
.dashboard-container {
  .welcome-card {
    .welcome-content {
      display: flex;
      align-items: center;

      .welcome-text {
        flex: 1;
        margin-left: 20px;

        h2 {
          font-size: 18px;
          color: #303133;
          margin-bottom: 8px;
        }

        p {
          color: #909399;
          font-size: 14px;
        }
      }
    }
  }
}
</style>
