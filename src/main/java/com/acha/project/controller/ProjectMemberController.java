package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import com.acha.project.model.dto.project.member.ProjectMemberAddRequestDTO;
import com.acha.project.model.dto.project.member.ProjectMemberRemoveRequestDTO;
import com.acha.project.service.ProjectMemberService;
import org.springframework.validation.annotation.Validated;
import java.util.List;
import com.acha.project.model.vo.project.member.ProjectMemberVO;



/**
 * 项目成员管理接口
 */
@RestController
@RequestMapping("/project/member")
@Slf4j
@Tag(name = "项目管理-团队成员", description = "项目人员组建、邀请、移除接口")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(ProjectMemberService projectMemberService) {
        this.projectMemberService = projectMemberService;
    }

    /**
     * 测试接口
     * @return 测试是否抢司
     */
    @GetMapping("/test")
    @Operation(summary = "测试接口")
    public BaseResponse<String> test() {
        return BaseResponse.success("ProjectMemberController 运行正常");
    }

    /**
     * 添加项目成员
     * @param requestDTO 包含项目ID、成员ID等信息
     * @return 返回添加是否成功
     */
    @PostMapping("/add")
    @Operation(summary = "添加成员入组")
    public BaseResponse<Boolean> addMember(@Validated @RequestBody ProjectMemberAddRequestDTO requestDTO) {
        boolean result = projectMemberService.addMember(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 移除项目成员
     * @param requestDTO 包含项目ID、成员ID等信息
     * @return 返回移除是否成功
     */
    @PostMapping("/remove")
    @Operation(summary = "移除项目成员")
    public BaseResponse<Boolean> removeMember(@Validated @RequestBody ProjectMemberRemoveRequestDTO requestDTO) {
        boolean result = projectMemberService.removeMember(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 获取项目所有成员
     * @param projectId 项目ID
     * @return 返回项目成员列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取项目下所有成员列表")
    public BaseResponse<List<ProjectMemberVO>> listMembers(@RequestParam("projectId") Long projectId) {
        List<ProjectMemberVO> result = projectMemberService.listMembers(projectId);
        return BaseResponse.success(result);
    }

}
