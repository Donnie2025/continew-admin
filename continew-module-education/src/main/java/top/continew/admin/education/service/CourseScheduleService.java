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

import top.continew.admin.education.model.req.CourseScheduleReq;
import top.continew.admin.education.model.resp.CourseScheduleResp;

import java.util.List;

/**
 * 课程固定时间 Service
 *
 * @author don
 * @since 2026/11/10
 */
public interface CourseScheduleService {

    /**
     * 获取课程的固定时间列表
     *
     * @param courseId 课程ID
     * @return 固定时间列表
     */
    List<CourseScheduleResp> listSchedulesByCourseId(Long courseId);

    /**
     * 获取固定时间详情
     *
     * @param id 固定时间ID
     * @return 固定时间信息
     */
    CourseScheduleResp getById(Long id);

    /**
     * 创建固定时间
     *
     * @param req 固定时间请求参数
     * @return 固定时间ID
     */
    Long create(CourseScheduleReq req);

    /**
     * 更新固定时间
     *
     * @param id  固定时间ID
     * @param req 固定时间请求参数
     */
    void update(Long id, CourseScheduleReq req);

    /**
     * 删除固定时间
     *
     * @param id 固定时间ID
     */
    void delete(Long id);

    /**
     * 批量删除固定时间
     *
     * @param ids 固定时间ID列表
     */
    void deleteBatch(List<Long> ids);
}
