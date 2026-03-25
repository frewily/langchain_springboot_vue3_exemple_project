<template>
  <div class="profile-container">
    <el-row :gutter="20">
      <!-- 左侧：头像卡片 -->
      <el-col :span="8">
        <el-card>
          <template #header><span>个人头像</span></template>
          <div class="avatar-section">
            <el-avatar :size="120" :src="profileForm.avatar || defaultAvatar" />
            <el-upload
              class="avatar-uploader"
              action="/api/file/upload"
              :headers="uploadHeaders"
              :data="{ bizType: 'avatar' }"
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              :on-success="handleAvatarSuccess"
            >
              <el-button type="primary" style="margin-top: 16px;">
                <el-icon><Upload /></el-icon> 更换头像
              </el-button>
            </el-upload>
            <div class="user-meta">
              <p class="meta-username">{{ userStore.userInfo?.username }}</p>
              <p class="meta-roles">
                <el-tag v-for="role in (userStore.userInfo?.roleNames || [])" :key="role" size="small" style="margin: 2px;">
                  {{ role }}
                </el-tag>
              </p>
              <p class="meta-time">注册时间：{{ userStore.userInfo?.createTime || '-' }}</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：信息编辑 -->
      <el-col :span="16">
        <el-card>
          <el-tabs v-model="activeTab">
            <!-- 基本资料 -->
            <el-tab-pane label="基本资料" name="info">
              <el-form ref="profileRef" :model="profileForm" :rules="profileRules" label-width="80px" style="max-width: 500px;">
                <el-form-item label="用户名">
                  <el-input :model-value="userStore.userInfo?.username" disabled />
                </el-form-item>
                <el-form-item label="昵称" prop="nickname">
                  <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
                </el-form-item>
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="profileForm.phone" placeholder="请输入手机号" maxlength="11" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="saving" @click="handleSaveProfile">保存修改</el-button>
                  <el-button @click="resetProfile">重置</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <!-- 修改密码 -->
            <el-tab-pane label="修改密码" name="password">
              <el-form ref="pwdRef" :model="pwdForm" :rules="pwdRules" label-width="100px" style="max-width: 500px;">
                <el-form-item label="原密码" prop="oldPassword">
                  <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
                </el-form-item>
                <el-form-item label="确认新密码" prop="confirmPassword">
                  <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="changingPwd" @click="handleChangePassword">确认修改</el-button>
                  <el-button @click="resetPwdForm">重置</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { updateProfile, changePassword } from '@/api/auth'

const userStore = useUserStore()
const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

const activeTab = ref('info')
const saving = ref(false)
const changingPwd = ref(false)
const profileRef = ref()
const pwdRef = ref()

const uploadHeaders = { Authorization: `Bearer ${userStore.token}` }

// ===== 基本资料 =====
const profileForm = reactive({
  nickname: '',
  email: '',
  phone: '',
  avatar: ''
})

const profileRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const initProfile = () => {
  const info = userStore.userInfo
  if (info) {
    profileForm.nickname = info.nickname || ''
    profileForm.email = info.email || ''
    profileForm.phone = info.phone || ''
    profileForm.avatar = info.avatar || ''
  }
}

const resetProfile = () => initProfile()

const handleSaveProfile = async () => {
  if (!profileRef.value) return
  await profileRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const res = await updateProfile(profileForm)
      // 更新本地 store
      userStore.userInfo = { ...userStore.userInfo, ...res.data }
      localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
      ElMessage.success('个人信息修改成功')
    } finally {
      saving.value = false
    }
  })
}

// ===== 头像上传 =====
const beforeAvatarUpload = (file) => {
  const isImage = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) { ElMessage.error('头像只能是 JPG/PNG/GIF/WEBP 格式'); return false }
  if (!isLt2M) { ElMessage.error('头像大小不能超过 2MB'); return false }
  return true
}

const handleAvatarSuccess = (response) => {
  if (response.code === 200) {
    profileForm.avatar = response.data.fileUrl
    // 自动保存
    handleSaveProfile()
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

// ===== 修改密码 =====
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirm = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为6-30个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

const resetPwdForm = () => {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdRef.value?.resetFields()
}

const handleChangePassword = async () => {
  if (!pwdRef.value) return
  await pwdRef.value.validate(async (valid) => {
    if (!valid) return
    changingPwd.value = true
    try {
      await changePassword({
        username: userStore.userInfo.username,
        oldPassword: pwdForm.oldPassword,
        newPassword: pwdForm.newPassword
      })
      ElMessage.success('密码修改成功，请重新登录')
      resetPwdForm()
      // 修改密码后退出登录
      setTimeout(() => {
        userStore.logout()
        window.location.href = '/login'
      }, 1500)
    } finally {
      changingPwd.value = false
    }
  })
}

onMounted(() => initProfile())
</script>

<style lang="scss" scoped>
.profile-container {
  .avatar-section {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 20px 0;

    .user-meta {
      margin-top: 20px;
      text-align: center;

      .meta-username {
        font-size: 18px;
        font-weight: 600;
        margin-bottom: 8px;
      }

      .meta-roles {
        margin-bottom: 8px;
      }

      .meta-time {
        font-size: 13px;
        color: #909399;
      }
    }
  }
}
</style>
