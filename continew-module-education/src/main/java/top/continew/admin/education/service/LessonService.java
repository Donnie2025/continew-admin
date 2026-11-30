/*
 * Copyright (c) 2022-present Charles7c Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package top.continew.admin.education.service;

import top.continew.starter.extension.crud.service.BaseService;
import top.continew.admin.education.model.query.LessonQuery;
import top.continew.admin.education.model.req.LessonReq;
import top.continew.admin.education.model.req.BatchLessonReq;
import top.continew.admin.education.model.resp.LessonDetailResp;
import top.continew.admin.education.model.resp.LessonResp;

import java.util.List;
import java.util.Map;

/**
 * 课堂业务接口
 *
 * @author don
 * @since 2025/06/24 23:39
 */
public interface LessonService extends BaseService<LessonResp, LessonDetailResp, LessonQuery, LessonReq> {

    /**
     * 获取班级的课节列表
     *
     * @param courseId 班级ID
     * @return 课节列表
     */
    List<LessonResp> listByCourseId(Long courseId);

    /**
     * 批量创建课节
     *
     * @param req 批量课节请求参数
     */
    void createBatch(BatchLessonReq req);

    /**
     * 获取教师课时统计
     *
     * @param query 查询条件
     * @return 教师课时统计（教师名称 -> 课时数）
     */
    Map<String, Long> getTeacherLessonStatistics(LessonQuery query);

    /**
     * 根据代理商编码获取所有课节
     *
     * @param agentCode 代理商编码
     * @return 课节列表
     */
    List<LessonResp> listLessonsByAgentCode(String agentCode);
}