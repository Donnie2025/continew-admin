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

package top.continew.admin.education.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import top.continew.starter.data.mp.base.BaseMapper;
import top.continew.admin.education.model.entity.LessonDO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 课堂 Mapper
 *
 * @author don
 * @since 2025/06/24 23:39
 */
public interface LessonMapper extends BaseMapper<LessonDO> {

    /**
     * 统计指定教师在指定日期范围内的课程数量
     *
     * @param teacherNames 教师姓名列表
     * @param startDate    开始日期
     * @param endDate      结束日期
     * @return 统计结果列表，每项包含 teacher_id, teacher_name, course_count
     */
    @Select("<script>" +
            "SELECT teacher_id, teacher_name, COUNT(*) as course_count " +
            "FROM edu_lesson " +
            "WHERE teacher_name IN " +
            "<foreach collection='teacherNames' item='name' open='(' separator=',' close=')'>" +
            "#{name}" +
            "</foreach> " +
            "AND DATE(start_time) BETWEEN #{startDate} AND #{endDate} " +
            "AND status = 1 " +
            "GROUP BY teacher_id, teacher_name" +
            "</script>")
    List<Map<String, Object>> countLessonsByTeachers(@Param("teacherNames") List<String> teacherNames,
                                                      @Param("startDate") LocalDate startDate,
                                                      @Param("endDate") LocalDate endDate);
}