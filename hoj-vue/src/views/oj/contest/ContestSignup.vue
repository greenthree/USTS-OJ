<template>
  <div class="signup-wrapper">
    <el-card class="signup-card" shadow="never" v-loading="loading">
      <div slot="header" class="signup-card-header">
        <span class="signup-title">{{ signupStatus.title || '校赛报名' }}</span>
        <el-tag
          v-if="statusTag.text"
          :type="statusTag.type"
          size="small"
          effect="plain"
        >
          {{ statusTag.text }}
        </el-tag>
      </div>

      <el-alert
        v-if="!loading && !signupStatus.open"
        :title="closedNoticeText"
        type="warning"
        show-icon
        :closable="false"
        class="signup-status-alert"
      ></el-alert>

      <!-- 未登录：简洁登录引导卡片，禁止填写表单 -->
      <div v-if="!isAuthenticated" class="login-guide-box">
        <i class="el-icon-user login-guide-icon"></i>
        <p class="login-guide-desc">
          请先登录 USTS-OJ 主站账号后再填写或查看校赛报名信息
        </p>
        <el-button type="primary" size="medium" @click="openLoginModal">
          登录主站账号
        </el-button>
      </div>

      <!-- 已登录且已提交（非编辑态）：报名回执卡片 -->
      <div
        v-else-if="signupStatus.signedUp && signupStatus.signup && !isEditing"
        class="receipt-box"
      >
        <div class="receipt-banner">
          <i class="el-icon-circle-check receipt-check-icon"></i>
          <span class="receipt-banner-text">您已完成本次校赛报名</span>
        </div>

        <el-row :gutter="20" class="receipt-grid">
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">USTS-OJ 账号</span>
              <span class="receipt-value">{{ signupStatus.signup.username || currentUsername }}</span>
            </div>
          </el-col>
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">QQ号</span>
              <span class="receipt-value">{{ signupStatus.signup.qqNumber }}</span>
            </div>
          </el-col>
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">姓名</span>
              <span class="receipt-value">{{ signupStatus.signup.realname }}</span>
            </div>
          </el-col>
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">学号</span>
              <span class="receipt-value">{{ signupStatus.signup.studentId }}</span>
            </div>
          </el-col>
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">学院</span>
              <span class="receipt-value">{{ signupStatus.signup.college }}</span>
            </div>
          </el-col>
          <el-col :xs="24" :sm="12" :md="12">
            <div class="receipt-item">
              <span class="receipt-label">专业班级</span>
              <span class="receipt-value">{{ signupStatus.signup.majorClass }}</span>
            </div>
          </el-col>
        </el-row>

        <div class="receipt-footer">
          <div class="receipt-meta">
            <span class="receipt-rank-status">
              公开榜单展示我的 OJ 账号：
              <el-tag
                size="mini"
                :type="signupStatus.signup.showOnPublicRank ? 'success' : 'info'"
              >
                {{ signupStatus.signup.showOnPublicRank ? '是' : '否' }}
              </el-tag>
            </span>
            <span v-if="signupStatus.signup.gmtCreate" class="receipt-time">
              提交时间：{{ signupStatus.signup.gmtCreate | localtime }}
            </span>
          </div>
          <div class="receipt-actions">
            <el-button
              type="danger"
              plain
              size="medium"
              :disabled="!signupStatus.open || canceling"
              :loading="canceling"
              @click="handleCancelSignup"
            >
              撤销报名
            </el-button>
            <el-button
              type="primary"
              size="medium"
              :disabled="!signupStatus.open || canceling"
              @click="enterEditMode"
            >
              修改报名信息
            </el-button>
          </div>
        </div>
      </div>

      <!-- 已登录（初次填写或修改模式）：3×2 对称响应式报名表单 -->
      <div v-else class="form-box">
        <el-form
          ref="signupForm"
          :model="form"
          :rules="rules"
          label-position="top"
          size="medium"
        >
          <!-- 第一行：USTS-OJ 账号 | QQ号 -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="USTS-OJ 账号">
                <el-input
                  :value="currentUsername"
                  readonly
                  disabled
                ></el-input>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="QQ号" prop="qqNumber">
                <el-input
                  v-model.trim="form.qqNumber"
                  maxlength="12"
                  placeholder="请输入 5-12 位数字 QQ 号"
                  :disabled="formDisabled"
                ></el-input>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第二行：姓名 | 学号 -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="姓名" prop="realname">
                <el-input
                  v-model.trim="form.realname"
                  maxlength="64"
                  placeholder="请输入真实姓名"
                  :disabled="formDisabled"
                ></el-input>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="学号" prop="studentId">
                <el-input
                  v-model.trim="form.studentId"
                  maxlength="20"
                  placeholder="请输入学号"
                  :disabled="formDisabled"
                ></el-input>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 第三行：学院 | 专业班级 -->
          <el-row :gutter="20">
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="学院" prop="college">
                <el-select
                  v-model="form.college"
                  filterable
                  placeholder="请选择学院"
                  style="width: 100%"
                  :disabled="formDisabled"
                >
                  <el-option
                    v-for="item in collegeList"
                    :key="item"
                    :label="item"
                    :value="item"
                  ></el-option>
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :md="12">
              <el-form-item label="专业班级" prop="majorClass">
                <el-input
                  v-model.trim="form.majorClass"
                  maxlength="100"
                  placeholder="如：计算机2401"
                  :disabled="formDisabled"
                ></el-input>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 底部操作栏：左勾选、右按钮 -->
          <div class="form-action-bar">
            <div class="action-left">
              <el-checkbox
                v-model="form.showOnPublicRank"
                :disabled="formDisabled"
              >
                公开榜单展示我的 OJ 账号
              </el-checkbox>
            </div>
            <div class="action-right">
              <template v-if="isEditing">
                <el-button
                  size="medium"
                  :disabled="submitting"
                  @click="handleCancelEdit"
                >
                  取消修改
                </el-button>
                <el-button
                  type="primary"
                  size="medium"
                  :loading="submitting"
                  :disabled="!signupStatus.open"
                  @click="handleSubmit"
                >
                  保存修改
                </el-button>
              </template>
              <template v-else>
                <el-button
                  size="medium"
                  :disabled="formDisabled"
                  @click="handleReset"
                >
                  重置
                </el-button>
                <el-button
                  type="primary"
                  size="medium"
                  :loading="submitting"
                  :disabled="!signupStatus.open"
                  @click="handleSubmit"
                >
                  提交报名
                </el-button>
              </template>
            </div>
          </div>
        </el-form>
      </div>
    </el-card>
  </div>
</template>

<script>
import { mapGetters, mapActions } from 'vuex';
import api from '@/common/api';
import mMessage from '@/common/message';

const USTS_COLLEGES = Object.freeze([
  '建筑与城市规划学院',
  '环境科学与工程学院',
  '土木工程学院',
  '电子与信息工程学院',
  '商学院',
  '文学院',
  '社会发展与公共管理学院',
  '马克思主义学院',
  '教育学院',
  '数学科学学院',
  '物理科学与技术学院',
  '化学与生命科学学院',
  '材料科学与工程学院',
  '艺术学院',
  '外国语学院',
  '音乐学院',
  '机械工程学院',
  '地理科学与测绘工程学院',
  '国际教育学院',
]);

function createDefaultForm() {
  return {
    qqNumber: '',
    realname: '',
    studentId: '',
    college: '',
    majorClass: '',
    showOnPublicRank: true,
  };
}

export default {
  name: 'ContestSignup',
  data() {
    const validateCollege = (rule, value, callback) => {
      if (!value || USTS_COLLEGES.indexOf(value) === -1) {
        callback(new Error('请选择有效的苏州科技大学学院'));
      } else {
        callback();
      }
    };
    return {
      loading: false,
      submitting: false,
      canceling: false,
      isEditing: false,
      collegeList: USTS_COLLEGES,
      signupStatus: {
        contestKey: '',
        title: '校赛报名',
        enabled: true,
        open: true,
        state: 'OPEN',
        statusMessage: '',
        startTime: null,
        endTime: null,
        username: '',
        signedUp: false,
        signup: null,
      },
      form: createDefaultForm(),
      rules: {
        qqNumber: [
          { required: true, message: '请输入QQ号', trigger: 'blur' },
          {
            pattern: /^\d{5,12}$/,
            message: 'QQ号需为 5-12 位数字',
            trigger: 'blur',
          },
        ],
        realname: [
          { required: true, message: '请输入真实姓名', trigger: 'blur' },
          {
            max: 64,
            message: '姓名长度不能超过 64 个字符',
            trigger: 'blur',
          },
        ],
        studentId: [
          { required: true, message: '请输入学号', trigger: 'blur' },
          {
            pattern: /^\d{6,20}$/,
            message: '学号需为 6-20 位数字',
            trigger: 'blur',
          },
        ],
        college: [
          { required: true, message: '请选择所属学院', trigger: 'change' },
          { validator: validateCollege, trigger: 'change' },
        ],
        majorClass: [
          { required: true, message: '请输入专业班级', trigger: 'blur' },
          {
            max: 100,
            message: '专业班级长度不能超过 100 个字符',
            trigger: 'blur',
          },
        ],
      },
    };
  },
  computed: {
    ...mapGetters(['isAuthenticated', 'userInfo']),
    currentUsername() {
      return this.signupStatus.username || this.userInfo.username || '';
    },
    formDisabled() {
      return !this.signupStatus.open || this.submitting;
    },
    closedNoticeText() {
      if (this.signupStatus.statusMessage) {
        return this.signupStatus.statusMessage;
      }
      if (this.signupStatus.state === 'NOT_STARTED') {
        return '本次校赛报名尚未开始';
      }
      if (this.signupStatus.state === 'ENDED') {
        return '本次校赛报名已截止，当前不可提交、修改或撤销';
      }
      return '当前校赛报名通道暂未开放';
    },
    statusTag() {
      if (this.isAuthenticated && this.signupStatus.signedUp && !this.isEditing) {
        return { text: '已报名', type: 'success' };
      }
      if (this.signupStatus.open) {
        return { text: '报名开放中', type: 'primary' };
      }
      if (this.signupStatus.state === 'NOT_STARTED') {
        return { text: '未开始', type: 'warning' };
      }
      if (this.signupStatus.state === 'ENDED') {
        return { text: '已截止', type: 'info' };
      }
      return { text: '未开放', type: 'info' };
    },
  },
  watch: {
    isAuthenticated(loggedIn) {
      this.isEditing = false;
      if (loggedIn) {
        this.loadSignupStatus();
      } else {
        this.signupStatus.signedUp = false;
        this.signupStatus.signup = null;
        this.signupStatus.username = '';
        this.form = createDefaultForm();
        this.loadPublicConfig();
      }
    },
  },
  mounted() {
    if (this.isAuthenticated) {
      this.loadSignupStatus();
    } else {
      this.loadPublicConfig();
    }
  },
  methods: {
    ...mapActions(['changeModalStatus']),
    openLoginModal() {
      this.changeModalStatus({
        mode: 'Login',
        visible: true,
      });
    },
    applyStatusResponse(data) {
      if (!data) {
        return;
      }
      this.signupStatus = Object.assign({}, this.signupStatus, data);
      if (data.title) {
        this.$store.dispatch('changeDomTitle', { title: data.title });
      }
    },
    loadPublicConfig() {
      this.loading = true;
      api.getContestSignupConfig().then(
        (res) => {
          this.loading = false;
          this.applyStatusResponse(res.data.data);
        },
        () => {
          this.loading = false;
        }
      );
    },
    loadSignupStatus() {
      this.loading = true;
      api.getMyContestSignup().then(
        (res) => {
          this.loading = false;
          const data = res.data.data;
          this.applyStatusResponse(data);
          if (!data.signedUp) {
            this.isEditing = false;
            this.form = createDefaultForm();
          }
        },
        () => {
          this.loading = false;
        }
      );
    },
    populateFormFromRecord(record) {
      if (!record) {
        this.form = createDefaultForm();
        return;
      }
      this.form = {
        qqNumber: record.qqNumber || '',
        realname: record.realname || '',
        studentId: record.studentId || '',
        college: record.college || '',
        majorClass: record.majorClass || '',
        showOnPublicRank:
          record.showOnPublicRank === undefined || record.showOnPublicRank === null
            ? true
            : Boolean(record.showOnPublicRank),
      };
    },
    enterEditMode() {
      if (!this.signupStatus.open) {
        return;
      }
      this.populateFormFromRecord(this.signupStatus.signup);
      this.isEditing = true;
      this.$nextTick(() => {
        if (this.$refs.signupForm) {
          this.$refs.signupForm.clearValidate();
        }
      });
    },
    handleCancelEdit() {
      this.isEditing = false;
      this.populateFormFromRecord(this.signupStatus.signup);
      this.$nextTick(() => {
        if (this.$refs.signupForm) {
          this.$refs.signupForm.clearValidate();
        }
      });
    },
    handleReset() {
      this.form = createDefaultForm();
      this.$nextTick(() => {
        if (this.$refs.signupForm) {
          this.$refs.signupForm.clearValidate();
        }
      });
    },
    handleSubmit() {
      if (!this.signupStatus.open || !this.$refs.signupForm) {
        return;
      }
      this.$refs.signupForm.validate((valid) => {
        if (!valid) {
          return;
        }
        this.submitting = true;
        const payload = {
          qqNumber: this.form.qqNumber,
          realname: this.form.realname,
          studentId: this.form.studentId,
          college: this.form.college,
          majorClass: this.form.majorClass,
          showOnPublicRank: Boolean(this.form.showOnPublicRank),
        };
        const wasEditing = this.isEditing;
        const request = wasEditing
          ? api.updateContestSignup(payload)
          : api.submitContestSignup(payload);
        request.then(
          (res) => {
            this.submitting = false;
            const saved = res.data.data;
            this.signupStatus.signedUp = true;
            this.signupStatus.signup = saved;
            this.isEditing = false;
            mMessage.success(wasEditing ? '报名信息已保存' : '报名提交成功');
          },
          () => {
            this.submitting = false;
          }
        );
      });
    },
    handleCancelSignup() {
      if (!this.signupStatus.open) {
        return;
      }
      this.$confirm(
        '确定要撤销本次校赛报名吗？撤销后在报名开放期内仍可重新提交报名。',
        '撤销报名确认',
        {
          confirmButtonText: '确定撤销',
          cancelButtonText: '取消',
          type: 'warning',
        }
      )
        .then(() => {
          this.canceling = true;
          api.cancelContestSignup().then(
            () => {
              this.canceling = false;
              this.signupStatus.signedUp = false;
              this.signupStatus.signup = null;
              this.isEditing = false;
              this.form = createDefaultForm();
              mMessage.success('已撤销报名');
            },
            () => {
              this.canceling = false;
            }
          );
        })
        .catch(() => {});
    },
  },
};
</script>

<style scoped>
.signup-wrapper {
  max-width: 780px;
  margin: 16px auto 32px;
}

.signup-card {
  background-color: #ffffff;
  border-radius: 4px;
}

.signup-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.signup-title {
  font-size: 20px;
  font-weight: 500;
  color: #303133;
  line-height: 28px;
}

.signup-status-alert {
  margin-bottom: 20px;
}

.login-guide-box {
  padding: 40px 16px 36px;
  text-align: center;
}

.login-guide-icon {
  font-size: 40px;
  color: #409eff;
  margin-bottom: 12px;
}

.login-guide-desc {
  font-size: 14px;
  color: #606266;
  margin: 0 0 22px;
  line-height: 1.6;
}

.form-box /deep/ .el-form-item {
  margin-bottom: 18px;
}

.form-box /deep/ .el-form-item__label {
  font-size: 13px;
  color: #495060;
  line-height: 22px;
  padding-bottom: 6px;
}

.form-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  gap: 12px;
}

.action-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.receipt-banner {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  margin-bottom: 18px;
  background-color: #f0f9eb;
  border: 1px solid #e1f3d8;
  border-radius: 4px;
}

.receipt-check-icon {
  font-size: 18px;
  color: #67c23a;
  margin-right: 8px;
}

.receipt-banner-text {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.receipt-grid .el-col {
  margin-bottom: 14px;
}

.receipt-item {
  padding: 12px 14px;
  background-color: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}

.receipt-label {
  display: block;
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.receipt-value {
  display: block;
  font-size: 14px;
  color: #303133;
  font-weight: 500;
  word-break: break-all;
}

.receipt-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.receipt-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.receipt-time {
  font-size: 12px;
  color: #909399;
}

.receipt-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

@media screen and (max-width: 767px) {
  .signup-wrapper {
    margin: 8px auto 24px;
  }

  .form-action-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .action-right {
    justify-content: flex-end;
  }

  .receipt-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .receipt-actions {
    justify-content: flex-end;
  }
}
</style>
