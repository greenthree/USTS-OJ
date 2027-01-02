<template>
  <div>
    <el-card>
      <div slot="header" class="admin-signup-header">
        <div>
          <span class="panel-title home-title">{{ $t('m.Contest_Signup') }}</span>
          <el-tag v-if="configInfo.contestKey" size="small" type="info" style="margin-left: 10px;">
            {{ configInfo.contestKey }}
          </el-tag>
          <el-tag
            size="small"
            :type="configInfo.open ? 'success' : 'warning'"
            style="margin-left: 6px;"
          >
            {{ configInfo.open ? '开放中' : '已关闭/不在开放期' }}
          </el-tag>
        </div>
        <div class="toolbar-actions">
          <el-select
            v-model="selectedCollege"
            clearable
            filterable
            size="small"
            placeholder="按学院筛选"
            style="width: 190px;"
            @change="handleSearch"
          >
            <el-option
              v-for="item in configInfo.colleges"
              :key="item"
              :label="item"
              :value="item"
            ></el-option>
          </el-select>
          <el-input
            v-model.trim="keyword"
            clearable
            size="small"
            placeholder="搜索账号/姓名/学号/QQ/专业班级"
            style="width: 240px;"
            @clear="handleSearch"
            @keyup.enter.native="handleSearch"
          >
            <el-button
              slot="append"
              icon="el-icon-search"
              @click="handleSearch"
            ></el-button>
          </el-input>
          <el-button
            type="primary"
            size="small"
            icon="el-icon-download"
            :loading="exporting"
            @click="handleExportCsv"
          >
            导出 CSV
          </el-button>
        </div>
      </div>

      <vxe-table
        :loading="loading"
        :data="signupList"
        auto-resize
        stripe
        align="center"
      >
        <vxe-table-column field="username" min-width="120" title="USTS-OJ 账号" show-overflow></vxe-table-column>
        <vxe-table-column field="email" min-width="170" title="邮箱" show-overflow></vxe-table-column>
        <vxe-table-column field="realname" min-width="100" title="姓名" show-overflow></vxe-table-column>
        <vxe-table-column field="studentId" min-width="120" title="学号" show-overflow></vxe-table-column>
        <vxe-table-column field="college" min-width="170" title="学院" show-overflow></vxe-table-column>
        <vxe-table-column field="majorClass" min-width="130" title="专业班级" show-overflow></vxe-table-column>
        <vxe-table-column field="qqNumber" min-width="115" title="QQ号" show-overflow></vxe-table-column>
        <vxe-table-column min-width="110" title="公开榜单展示">
          <template v-slot="{ row }">
            <el-tag size="mini" :type="row.showOnPublicRank ? 'success' : 'info'">
              {{ row.showOnPublicRank ? '是' : '否' }}
            </el-tag>
          </template>
        </vxe-table-column>
        <vxe-table-column min-width="155" title="报名时间">
          <template v-slot="{ row }">
            {{ row.gmtCreate | localtime }}
          </template>
        </vxe-table-column>
      </vxe-table>

      <div class="panel-options">
        <el-pagination
          class="page"
          layout="total, sizes, prev, pager, next"
          :page-sizes="[20, 50, 100]"
          :page-size="limit"
          :current-page.sync="currentPage"
          :total="total"
          @current-change="fetchSignupList"
          @size-change="handleSizeChange"
        ></el-pagination>
      </div>
    </el-card>
  </div>
</template>

<script>
import { mapGetters } from 'vuex';
import api from '@/common/api';
import mMessage from '@/common/message';

export default {
  name: 'AdminContestSignupList',
  data() {
    return {
      loading: false,
      exporting: false,
      signupList: [],
      total: 0,
      currentPage: 1,
      limit: 20,
      keyword: '',
      selectedCollege: '',
      configInfo: {
        contestKey: '',
        open: false,
        colleges: [],
      },
    };
  },
  computed: {
    ...mapGetters(['isSuperAdmin', 'isMainAdmin']),
  },
  mounted() {
    if (!this.isSuperAdmin && !this.isMainAdmin) {
      mMessage.error('对不起，您无权限访问校赛报名管理！');
      this.$router.replace('/admin/dashboard');
      return;
    }
    this.fetchConfig();
    this.fetchSignupList();
  },
  methods: {
    fetchConfig() {
      api.getContestSignupConfig().then((res) => {
        if (res.data && res.data.data) {
          this.configInfo = Object.assign({}, this.configInfo, res.data.data);
        }
      });
    },
    fetchSignupList() {
      this.loading = true;
      api
        .admin_getContestSignupList({
          currentPage: this.currentPage,
          limit: this.limit,
          keyword: this.keyword,
          college: this.selectedCollege,
        })
        .then(
          (res) => {
            this.loading = false;
            const page = res.data.data || {};
            this.signupList = page.records || [];
            this.total = page.total || 0;
          },
          () => {
            this.loading = false;
          }
        );
    },
    handleSearch() {
      this.currentPage = 1;
      this.fetchSignupList();
    },
    handleSizeChange(size) {
      this.limit = size;
      this.currentPage = 1;
      this.fetchSignupList();
    },
    handleExportCsv() {
      this.exporting = true;
      api
        .admin_exportContestSignupCsv(this.configInfo.contestKey)
        .then(() => {
          this.exporting = false;
        })
        .catch(() => {
          this.exporting = false;
        });
    },
  },
};
</script>

<style scoped>
.admin-signup-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
</style>
