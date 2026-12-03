# 工单流程 v3 数据库迁移

本次数据库变更用于支持：

- 工单主表与岗位任务拆分
- 岗位内容点进度 `data_count / required_count`
- 段长、跟班、车间三级审批
- 段长、跟班验证员、车间验证员的数据范围
- 甲乙班双确认交班
- 验证动作历史与班次审计

## 文件顺序

1. `20261116_workflow_v3_preflight.sql`
2. `20261116_workflow_v3_consolidated.sql`
3. `20261116_workflow_v3_verify.sql`

如果目标库已经执行过整理版迁移，只需要再执行：

`20261116_work_order_admin_crud.sql`

该增量脚本用于支持管理后台工单增删改查，并采用软删除。

岗位线别范围迁移：

`20261117_post_line_scope.sql`

五个公共岗位会标记为 `ALL`，人员岗位关系中的线别统一写 `NULL`。

## 目标库前提

目标库必须已经具备项目原有基础表：

`section_type`、`t_user`、`t_org`、`t_org_role`、`t_user_org`、
`t_user_post`、`t_post`、`work`、`verification_data`

## 执行示例

```powershell
Get-Content -Raw .\db\migration\20261116_workflow_v3_preflight.sql |
  mysql -h <host> -P <port> -u <user> -p <database>

Get-Content -Raw .\db\migration\20261116_workflow_v3_consolidated.sql |
  mysql -h <host> -P <port> -u <user> -p <database>

Get-Content -Raw .\db\migration\20261116_workflow_v3_verify.sql |
  mysql -h <host> -P <port> -u <user> -p <database>
```

## 注意事项

- 执行前先备份数据库。
- `work.batchNo` 如存在重复值，需要先确认保留哪条历史工单。
- 迁移不会删除 `work`、`verification_data`。
- 迁移会为历史工单补齐 19 个岗位任务。
- `verification_segment.required_count` 是岗位要求内容点数。
- `work_order_task.data_count` 是当前工单已上传内容点数。
- 审批状态由 `work_order_task.status` 独立保存，不参与 `3/5` 进度计算。
