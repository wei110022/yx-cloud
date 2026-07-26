import type { PageDomain, BaseEntity } from "../common";

/** 租户分页查询参数 */
export interface TenantQueryParams extends PageDomain {
  /** 租户名称 */
  tenantName?: string;
  /** 绑定域名 */
  domain?: string;
  /** 状态（0正常 1禁用） */
  status?: string;
}

/** 租户信息 */
export interface SysTenant extends BaseEntity {
  /** 租户ID */
  tenantId?: number;
  /** 租户名称 */
  tenantName?: string;
  /** 绑定域名 */
  domain?: string;
  /** 状态（0正常 1禁用） */
  status?: '0' | '1';
  /** 到期时间（空表示永不过期） */
  expireTime?: string;
  /** 联系人姓名 */
  contactName?: string;
  /** 联系人电话 */
  contactPhone?: string;
}

/** 租户初始化结果（新建成功返回初始账号） */
export interface TenantInitResult {
  /** 初始管理员账号 */
  account?: string;
  /** 初始密码 */
  password?: string;
}
