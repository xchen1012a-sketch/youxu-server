package com.youxu.module.infra.service.codegen.inner;

import com.baomidou.mybatisplus.annotation.DbType;
import com.youxu.module.infra.dal.dataobject.codegen.CodegenColumnDO;
import com.youxu.module.infra.dal.dataobject.codegen.CodegenTableDO;
import com.youxu.module.infra.enums.codegen.CodegenFrontTypeEnum;
import com.youxu.module.infra.enums.codegen.CodegenTemplateTypeEnum;
import com.youxu.module.infra.framework.codegen.config.CodegenProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CodegenEngineTest {

    private final CodegenEngine engine = new CodegenEngine();

    @BeforeEach
    void initEngine() {
        var config = new CodegenProperties().setBasePackage("com.youxu").setVoType(10)
                .setDeleteBatchEnable(true).setImportEnable(false).setUnitTestEnable(false);
        ReflectionTestUtils.setField(engine, "codegenProperties", config);
        engine.initGlobalBindingMap();
    }

    @Test
    void dateRangeUsesWebAntdPublicUtils() {
        var table = table("record", "Record", CodegenTemplateTypeEnum.ONE);
        var files = engine.execute(DbType.MYSQL, table, columns(), List.of(), List.of());

        assertDateRange(files.get("youxu-admin/apps/web-antd/src/views/sample/record/index.vue"));
    }

    @Test
    void mobileDateFilterUsesThePublicEasycomComponent() {
        var table = table("record", "Record", CodegenTemplateTypeEnum.ONE)
                .setFrontType(CodegenFrontTypeEnum.VUE3_ADMIN_UNIAPP_WOT.getType());
        var files = engine.execute(DbType.MYSQL, table, columns(), List.of(), List.of());

        assertThat(files.entrySet())
                .filteredOn(file -> file.getKey().endsWith("/src/pages-sample/record/components/search-form.vue"))
                .singleElement()
                .satisfies(file -> assertThat(file.getValue()).contains("<yx-search-date-range", "formData.createTime"));
    }

    @Test
    void erpDateRangeUsesWebAntdPublicUtils() {
        var master = table("batch", "Batch", CodegenTemplateTypeEnum.MASTER_ERP);
        var sub = table("entry", "Entry", CodegenTemplateTypeEnum.SUB).setSubJoinColumnId(4L).setSubJoinMany(true);
        var subColumns = new ArrayList<>(columns());
        subColumns.add(column(4L, "batch_id", "batchId", "Long"));
        var files = engine.execute(DbType.MYSQL, master, columns(), List.of(sub), List.of(subColumns));

        assertDateRange(files.get("youxu-admin/apps/web-antd/src/views/sample/batch/modules/entry-list.vue"));
    }

    private static void assertDateRange(String page) {
        assertThat(page).contains("import { getRangePickerDefaultProps } from '#/utils'",
                "<RangePicker", "getRangePickerDefaultProps()", "queryParams.createTime")
                .doesNotContain("getDictOptions", "DictTag", "Select");
    }

    @Test
    void dictAndDateImportOnlyUsedComponents() {
        var table = table("ticket", "Ticket", CodegenTemplateTypeEnum.ONE);
        var fields = new ArrayList<>(columns());
        fields.get(1).setListOperation(false);
        fields.add(column(4L, "status", "status", "Integer").setHtmlType("radio").setDictType("common_status"));
        var files = engine.execute(DbType.MYSQL, table, fields, List.of(), List.of());

        assertThat(files.get("youxu-admin/apps/web-antd/src/views/sample/ticket/index.vue"))
                .contains("import { getDictOptions }", "import { DictTag }", "Select", "DICT_TYPE.COMMON_STATUS")
                .doesNotContain("Input");
    }

    private static CodegenTableDO table(String business, String name, CodegenTemplateTypeEnum type) {
        return new CodegenTableDO().setScene(1).setFrontType(41).setTemplateType(type.getType())
                .setModuleName("sample").setBusinessName(business).setTableName("sample_" + business)
                .setClassName("Sample" + name).setClassComment(name).setTableComment(name)
                .setParentMenuId(1L).setAuthor("test");
    }

    private static List<CodegenColumnDO> columns() {
        return List.of(
                column(1L, "id", "id", "Long").setPrimaryKey(true).setCreateOperation(false).setListOperation(false),
                column(2L, "name", "name", "String").setListOperationCondition("LIKE"),
                column(3L, "create_time", "createTime", "LocalDateTime").setHtmlType("datetime")
                        .setCreateOperation(false).setUpdateOperation(false).setListOperationCondition("BETWEEN"));
    }

    private static CodegenColumnDO column(long id, String name, String field, String type) {
        return new CodegenColumnDO().setId(id).setColumnName(name).setColumnComment(name)
                .setJavaField(field).setJavaType(type).setNullable(false).setPrimaryKey(false)
                .setCreateOperation(true).setUpdateOperation(true).setListOperation(true)
                .setListOperationResult(true).setHtmlType("input").setListOperationCondition("=");
    }
}
