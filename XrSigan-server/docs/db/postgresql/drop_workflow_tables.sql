-- ============================================
-- 删除流程管理模块相关表（PostgreSQL）
-- ============================================
-- 适用场景：曾启用过流程管理，现改为 app.workflow.enabled=false 并清理数据库。
-- 警告：将永久删除所有审批流程配置、审批记录及 Flowable 运行时/历史数据！
-- 用法：psql -U xrsigan -d xrsigan -f docs/db/postgresql/drop_workflow_tables.sql
-- ============================================

-- 1. 清理流程相关权限
DELETE FROM role_permissions rp
USING permissions p
WHERE rp.permission_id = p.id
  AND p.resource IN ('processes', 'tasks');

DELETE FROM permissions
WHERE resource IN ('processes', 'tasks');

-- 2. 删除审批业务表
DROP TABLE IF EXISTS approval_records CASCADE;
DROP TABLE IF EXISTS approval_nodes CASCADE;
DROP TABLE IF EXISTS approval_processes CASCADE;

-- 3. Flowable 6.8 BPMN 流程引擎表（PostgreSQL 默认小写；兼引号大写）
-- 小写
DROP TABLE IF EXISTS act_ru_variable CASCADE;
DROP TABLE IF EXISTS act_ru_timer_job CASCADE;
DROP TABLE IF EXISTS act_ru_task CASCADE;
DROP TABLE IF EXISTS act_ru_suspended_job CASCADE;
DROP TABLE IF EXISTS act_ru_job CASCADE;
DROP TABLE IF EXISTS act_ru_identitylink CASCADE;
DROP TABLE IF EXISTS act_ru_history_job CASCADE;
DROP TABLE IF EXISTS act_ru_external_job CASCADE;
DROP TABLE IF EXISTS act_ru_execution CASCADE;
DROP TABLE IF EXISTS act_ru_event_subscr CASCADE;
DROP TABLE IF EXISTS act_ru_entitylink CASCADE;
DROP TABLE IF EXISTS act_ru_deadletter_job CASCADE;
DROP TABLE IF EXISTS act_ru_actinst CASCADE;

DROP TABLE IF EXISTS act_hi_varinst CASCADE;
DROP TABLE IF EXISTS act_hi_tsk_log CASCADE;
DROP TABLE IF EXISTS act_hi_taskinst CASCADE;
DROP TABLE IF EXISTS act_hi_procinst CASCADE;
DROP TABLE IF EXISTS act_hi_identitylink CASCADE;
DROP TABLE IF EXISTS act_hi_entitylink CASCADE;
DROP TABLE IF EXISTS act_hi_detail CASCADE;
DROP TABLE IF EXISTS act_hi_comment CASCADE;
DROP TABLE IF EXISTS act_hi_attachment CASCADE;
DROP TABLE IF EXISTS act_hi_actinst CASCADE;

DROP TABLE IF EXISTS act_ge_bytearray CASCADE;
DROP TABLE IF EXISTS act_ge_property CASCADE;

DROP TABLE IF EXISTS act_re_procdef CASCADE;
DROP TABLE IF EXISTS act_re_model CASCADE;
DROP TABLE IF EXISTS act_re_deployment CASCADE;
DROP TABLE IF EXISTS act_procdef_info CASCADE;
DROP TABLE IF EXISTS act_evt_log CASCADE;

DROP TABLE IF EXISTS act_id_priv_mapping CASCADE;
DROP TABLE IF EXISTS act_id_priv CASCADE;
DROP TABLE IF EXISTS act_id_membership CASCADE;
DROP TABLE IF EXISTS act_id_info CASCADE;
DROP TABLE IF EXISTS act_id_group CASCADE;
DROP TABLE IF EXISTS act_id_user CASCADE;
DROP TABLE IF EXISTS act_id_token CASCADE;
DROP TABLE IF EXISTS act_id_property CASCADE;
DROP TABLE IF EXISTS act_id_bytearray CASCADE;

DROP TABLE IF EXISTS flw_ru_batch_part CASCADE;
DROP TABLE IF EXISTS flw_ru_batch CASCADE;
DROP TABLE IF EXISTS flw_event_resource CASCADE;
DROP TABLE IF EXISTS flw_event_deployment CASCADE;
DROP TABLE IF EXISTS flw_event_definition CASCADE;
DROP TABLE IF EXISTS flw_channel_definition CASCADE;
DROP TABLE IF EXISTS flw_ev_databasechangelog CASCADE;
DROP TABLE IF EXISTS flw_ev_databasechangeloglock CASCADE;

DROP TABLE IF EXISTS act_app_appdef CASCADE;
DROP TABLE IF EXISTS act_app_deployment_resource CASCADE;
DROP TABLE IF EXISTS act_app_deployment CASCADE;
DROP TABLE IF EXISTS act_cmmn_hi_plan_item_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_hi_mil_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_hi_case_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_ru_mil_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_ru_sentry_part_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_ru_plan_item_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_ru_case_inst CASCADE;
DROP TABLE IF EXISTS act_cmmn_casedef CASCADE;
DROP TABLE IF EXISTS act_cmmn_deployment_resource CASCADE;
DROP TABLE IF EXISTS act_cmmn_deployment CASCADE;
DROP TABLE IF EXISTS act_dmn_hi_decision_execution CASCADE;
DROP TABLE IF EXISTS act_dmn_decision CASCADE;
DROP TABLE IF EXISTS act_dmn_deployment_resource CASCADE;
DROP TABLE IF EXISTS act_dmn_deployment CASCADE;

DROP TABLE IF EXISTS act_dmn_databasechangelog CASCADE;
DROP TABLE IF EXISTS act_dmn_databasechangeloglock CASCADE;
DROP TABLE IF EXISTS act_fo_databasechangelog CASCADE;
DROP TABLE IF EXISTS act_fo_databasechangeloglock CASCADE;
DROP TABLE IF EXISTS act_co_databasechangelog CASCADE;
DROP TABLE IF EXISTS act_co_databasechangeloglock CASCADE;
DROP TABLE IF EXISTS act_app_databasechangelog CASCADE;
DROP TABLE IF EXISTS act_app_databasechangeloglock CASCADE;
DROP TABLE IF EXISTS act_cmmn_databasechangelog CASCADE;
DROP TABLE IF EXISTS act_cmmn_databasechangeloglock CASCADE;

-- 大写（若建表时使用了引号）
DROP TABLE IF EXISTS "ACT_RU_VARIABLE" CASCADE;
DROP TABLE IF EXISTS "ACT_RU_TASK" CASCADE;
DROP TABLE IF EXISTS "ACT_RU_EXECUTION" CASCADE;
DROP TABLE IF EXISTS "ACT_RU_ACTINST" CASCADE;
DROP TABLE IF EXISTS "ACT_RU_ENTITYLINK" CASCADE;
DROP TABLE IF EXISTS "ACT_RU_EXTERNAL_JOB" CASCADE;
DROP TABLE IF EXISTS "ACT_RE_DEPLOYMENT" CASCADE;
DROP TABLE IF EXISTS "ACT_RE_PROCDEF" CASCADE;
DROP TABLE IF EXISTS "ACT_GE_BYTEARRAY" CASCADE;
DROP TABLE IF EXISTS "ACT_HI_ENTITYLINK" CASCADE;
DROP TABLE IF EXISTS "ACT_HI_TSK_LOG" CASCADE;
DROP TABLE IF EXISTS "ACT_EVT_LOG" CASCADE;
DROP TABLE IF EXISTS "ACT_PROCDEF_INFO" CASCADE;
