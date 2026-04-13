package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import com.acha.project.model.dto.project.task.ProjectTaskAssignRequestDTO;
import com.acha.project.model.dto.project.task.TaskStatusUpdateRequestDTO;
import com.acha.project.model.vo.project.task.ProjectTaskVO;
import com.acha.project.service.ProjectTaskService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 项目任务管理接口
 */
@RestController
@RequestMapping("/project/task")
@Slf4j
@Tag(name = "项目管理-任务分配", description = "任务派发、进度更新、查询接口")
public class ProjectTaskController {

    @Resource
    private ProjectTaskService projectTaskService;
    /**
     * 任务派发给指定员工
     * @param request 包含项目ID、任务描述、执行人、截止日期等信息
     * @return 返回派发是否成功
     */    @PostMapping("/assign")
    @Operation(summary = "任务派发", description = "将项目任务分配给指定的员工")
    public BaseResponse<String> assignTask(@RequestBody @Valid ProjectTaskAssignRequestDTO request) {
        projectTaskService.assignTask(request);
        return BaseResponse.success("任务派发成功");
    }

    /**
     * 更新任务进度
     * @param request 包含任务ID、新状态(0=未开始/1=执行中/2=已完成)等信息
     * @return 返回更新是否成功
     */
    @PostMapping("/updateStatus")
    @Operation(summary = "更新任务进度", description = "执行人员汇报任务进度(开始做/已完成)")
    public BaseResponse<String> updateTaskStatus(@RequestBody @Valid TaskStatusUpdateRequestDTO request) {
        projectTaskService.updateTaskStatus(request);
        return BaseResponse.success("任务进度更新成功");
    }
    /**
     * 查询项目下所有任务
     * @param projectId 项目ID
     * @return 返回任务列表（含执行人姓名、超期状态等）
     */    @GetMapping("/list/{projectId}")
    @Operation(summary = "查询项目下所有任务列表", description = "用于进度大盘展示计算，包含真实的执行人姓名和逾期状态计算")
    public BaseResponse<List<ProjectTaskVO>> listTasksByProjectId(@PathVariable("projectId") Long projectId) {
        return BaseResponse.success(projectTaskService.listTasksByProjectId(projectId));
    }
}
