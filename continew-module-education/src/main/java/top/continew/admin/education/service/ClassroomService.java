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

import top.continew.admin.education.model.resp.TeacherSimpleResp;
import top.continew.admin.education.model.resp.StudentSimpleResp;

import java.util.List;

/**
 * 教室管理业务接口
 *
 * @author don
 * @since 2026/11/07
 */
public interface ClassroomService {

    /**
     * 获取当前登录教师管理的代理商下的所有教师
     *
     * @return 教师列表
     */
    List<TeacherSimpleResp> getTeachersByAdminAgents();

    /**
     * 获取当前登录教师管理的代理商下的所有学生
     *
     * @return 学生列表
     */
    List<StudentSimpleResp> getStudentsByAdminAgents();
}
