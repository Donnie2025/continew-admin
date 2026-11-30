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

package top.continew.admin.education.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import top.continew.starter.extension.crud.service.BaseServiceImpl;
import top.continew.admin.education.mapper.AgentMapper;
import top.continew.admin.education.mapper.BookingMapper;
import top.continew.admin.education.mapper.FixedBookingMapper;
import top.continew.admin.education.mapper.StudentMapper;
import top.continew.admin.education.mapper.AccountMapper;
import top.continew.admin.education.mapper.TransactionMapper;
import top.continew.admin.education.model.entity.AccountDO;
import top.continew.admin.education.model.entity.AgentDO;
import top.continew.admin.education.model.entity.BookingDO;
import top.continew.admin.education.model.entity.FixedBookingDO;
import top.continew.admin.education.model.entity.StudentDO;
import top.continew.admin.education.model.entity.StudentDO;
import top.continew.admin.education.model.entity.TransactionDO;
import top.continew.admin.education.model.query.StudentQuery;
import top.continew.admin.education.model.req.StudentAdjustBalanceReq;
import top.continew.admin.education.model.req.StudentBatchImportReq;
import top.continew.admin.education.model.req.StudentReq;
import top.continew.admin.education.model.req.StudentUpdateReq;
import top.continew.admin.education.model.resp.StudentBatchImportResp;
import top.continew.admin.education.model.resp.StudentDetailResp;
import top.continew.admin.education.model.resp.StudentResp;
import top.continew.admin.education.model.resp.StudentStatsResp;
import top.continew.admin.education.model.resp.TransactionResp;
import top.continew.admin.education.service.StudentService;
import top.continew.admin.education.service.ClassinUserService;
import top.continew.admin.education.service.InstitutionService;
import top.continew.admin.education.util.InstitutionUtil;
import top.continew.admin.education.client.ClassinClient;
import top.continew.admin.education.model.entity.ClassinUserDO;
import top.continew.admin.education.constant.ClassinConstants;
import top.continew.admin.education.enums.TransactionTypeEnum;
import top.continew.admin.education.enums.UserType;

import top.continew.starter.extension.crud.model.query.PageQuery;
import top.continew.starter.extension.crud.model.resp.PageResp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import cn.hutool.core.util.StrUtil;

/**
 * 学生管理业务实现
 *
 * @author don
 * @since 2025/04/20 01:32
 */
@Slf4j
@Service
public class StudentServiceImpl extends BaseServiceImpl<StudentMapper, StudentDO, StudentResp, StudentDetailResp, StudentQuery, StudentReq> implements StudentService {

    private static final Map<String, String> AGENT_NAME_OVERRIDE_MAP = new HashMap<>();

    static {
        AGENT_NAME_OVERRIDE_MAP.put("高能少年团150", "gnsnt15");
        AGENT_NAME_OVERRIDE_MAP.put("高能少年团140", "gnsnt15");
    }

    private final ClassinClient classinClient;
    private final ClassinUserService classinUserService;
    private final InstitutionService institutionService;
    private final AgentMapper agentMapper;
    private final AccountMapper accountMapper;
    private final BookingMapper bookingMapper;
    private final FixedBookingMapper fixedBookingMapper;
    private final TransactionMapper transactionMapper;

    public StudentServiceImpl(ClassinClient classinClient,
                              ClassinUserService classinUserService,
                              InstitutionService institutionService,
                              AgentMapper agentMapper,
                              AccountMapper accountMapper,
                              BookingMapper bookingMapper,
                              FixedBookingMapper fixedBookingMapper,
                              TransactionMapper transactionMapper) {
        this.classinClient = classinClient;
        this.classinUserService = classinUserService;
        this.institutionService = institutionService;
        this.agentMapper = agentMapper;
        this.accountMapper = accountMapper;
        this.bookingMapper = bookingMapper;
        this.fixedBookingMapper = fixedBookingMapper;
        this.transactionMapper = transactionMapper;
    }

    @Override
    public PageResp<StudentResp> page(StudentQuery query, PageQuery pageQuery) {
        PageResp<StudentResp> pageResp = super.page(query, pageQuery);
        enrichWithActiveCards(pageResp.getList());
        enrichWithPaidBalance(pageResp.getList());
        return pageResp;
    }

    private void enrichWithPaidBalance(List<StudentResp> students) {
        if (students == null || students.isEmpty()) {
            return;
        }
        List<Long> studentIds = students.stream().map(StudentResp::getId).collect(Collectors.toList());
        // 查询 PAID 类型账户余额
        List<AccountDO> paidAccounts = accountMapper.selectList(new LambdaQueryWrapper<AccountDO>()
            .eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .in(AccountDO::getUserId, studentIds)
            .eq(AccountDO::getStatus, 1)
            .eq(AccountDO::getAccountType, "PAID"));
        Map<Long, BigDecimal> paidBalanceMap = paidAccounts.stream()
            .collect(Collectors.toMap(
                AccountDO::getUserId,
                AccountDO::getBalance,
                BigDecimal::add
            ));
        students.forEach(s -> s.setPaidBalance(paidBalanceMap.getOrDefault(s.getId(), BigDecimal.ZERO)));
    }

    private void enrichWithActiveCards(List<StudentResp> students) {
        if (students == null || students.isEmpty()) {
            return;
        }
        List<Long> studentIds = students.stream().map(StudentResp::getId).collect(Collectors.toList());
        // 只查询 PAID 类型的账户
        List<AccountDO> accounts = accountMapper.selectList(new LambdaQueryWrapper<AccountDO>()
            .eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .in(AccountDO::getUserId, studentIds)
            .eq(AccountDO::getStatus, 1)
            .eq(AccountDO::getAccountType, "PAID"));
        Map<Long, List<StudentResp.CardBriefInfo>> cardMap = accounts.stream()
            .collect(Collectors.groupingBy(AccountDO::getUserId, Collectors.mapping(a -> StudentResp.CardBriefInfo
                .builder()
                .cardName(a.getRemark())
                .cardType(a.getAccountType())
                .balance(a.getBalance())
                .expireDate(a.getExpireDate())
                .build(), Collectors.toList())));
        students.forEach(s -> s.setActiveCards(cardMap.getOrDefault(s.getId(), List.of())));
    }

    @Override
    protected QueryWrapper<StudentDO> buildQueryWrapper(StudentQuery query) {
        QueryWrapper<StudentDO> queryWrapper = super.buildQueryWrapper(query);

        // 默认只显示启用状态的学生
        queryWrapper.eq("status", 1);

        log.debug("学生查询条件: {}", queryWrapper.getTargetSql());
        return queryWrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(StudentReq req) {
        // 设置默认值：不允许录课
        StudentDO student = new StudentDO();
        BeanUtils.copyProperties(req, student);
        student.setEnableRecording(0);
        student.setRegisterTime(LocalDateTime.now());
        student.setStatus(1);

        // 使用统一的机构ID获取逻辑
        Long institutionId = InstitutionUtil.getEffectiveInstitutionId(institutionService, "为新增学生设置");
        student.setInstitutionId(institutionId);

        baseMapper.insert(student);
        return student.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(StudentReq req, Long id) {
        super.update(req, id);
    }

    @Override
    public List<StudentResp> searchStudents(String keyword) {
        // 构建查询条件
        LambdaQueryWrapper<StudentDO> queryWrapper = Wrappers.lambdaQuery(StudentDO.class)
            .eq(StudentDO::getStatus, 1) // 状态为启用
            .orderByDesc(StudentDO::getCreateTime); // 按创建时间倒序

        // 如果关键字不为空，则添加名字或手机号的模糊查询条件
        if (StringUtils.hasText(keyword)) {
            queryWrapper.and(wrapper -> wrapper.like(StudentDO::getName, keyword)
                .or()
                .like(StudentDO::getPhone, keyword));
        }

        // 执行查询并转换为响应对象
        List<StudentDO> studentList = this.baseMapper.selectList(queryWrapper);
        return studentList.stream().map(this::convert).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentBatchImportResp batchImport(StudentBatchImportReq req) {
        log.info("开始批量导入学生数据");

        // 构建代理商别名→code 映射表
        Map<String, String> aliasToCodeMap = new HashMap<>(AGENT_NAME_OVERRIDE_MAP);
        List<AgentDO> agents = agentMapper.selectList(new LambdaQueryWrapper<AgentDO>().eq(AgentDO::getStatus, 1));
        for (AgentDO agent : agents) {
            if (StrUtil.isNotBlank(agent.getAlias())) {
                aliasToCodeMap.put(agent.getAlias(), agent.getCode());
            }
        }

        // 解析导入数据
        String[] lines = req.getImportData().split("\n");
        List<StudentBatchImportResp.ImportFailureDetail> failures = new ArrayList<>();
        List<StudentBatchImportResp.ImportWarningDetail> warnings = new ArrayList<>();
        int successCount = 0;

        // 逐行处理
        for (String line : lines) {
            if (StrUtil.isBlank(line)) {
                continue;
            }

            try {
                // 解析每行数据（格式：学生姓名\t手机号码[\t代理商名称]）
                String[] parts = line.trim().split("\t");
                if (parts.length < 2) {
                    failures.add(StudentBatchImportResp.ImportFailureDetail.builder()
                        .studentName(line.trim())
                        .reason("数据格式错误，应为：学生姓名[Tab]手机号码")
                        .build());
                    continue;
                }

                String studentName = parts[0].trim();
                String phone = parts[1].trim();
                String agentName = parts.length >= 3 ? parts[2].trim() : "";

                // 解析代理商code
                String agentCode = StrUtil.isNotBlank(agentName) ? aliasToCodeMap.get(agentName) : null;

                // 代理商名称有填但匹配不到，记录警告
                if (StrUtil.isNotBlank(agentName) && agentCode == null) {
                    warnings.add(StudentBatchImportResp.ImportWarningDetail.builder()
                        .studentName(parts[0].trim())
                        .phone(parts.length >= 2 ? parts[1].trim() : "")
                        .message("代理商 [" + agentName + "] 未识别，已按无代理商导入")
                        .build());
                }

                // 验证手机号格式（非空即可，支持国际号码）
                if (StrUtil.isBlank(phone)) {
                    failures.add(StudentBatchImportResp.ImportFailureDetail.builder()
                        .studentName(studentName)
                        .phone(phone)
                        .reason("手机号码不能为空")
                        .build());
                    continue;
                }

                // 检查学生是否已存在（通过手机号）
                StudentDO existingStudent = baseMapper.selectOne(Wrappers.lambdaQuery(StudentDO.class)
                    .eq(StudentDO::getPhone, phone));

                if (existingStudent != null) {
                    // 学生已存在，更新姓名和代理商
                    existingStudent.setName(studentName);
                    if (agentCode != null) {
                        existingStudent.setAgentCode(agentCode);
                    }
                    baseMapper.updateById(existingStudent);
                    log.debug("更新学生[{}]，手机号：{}，代理商：{}", studentName, phone, agentCode);
                } else {
                    // 创建新学生
                    StudentDO newStudent = new StudentDO();
                    newStudent.setName(studentName);
                    newStudent.setPhone(phone);
                    newStudent.setAgentCode(agentCode);
                    newStudent.setGender("female"); // 默认性别
                    newStudent.setRegisterTime(LocalDateTime.now());
                    // 注意：密码管理已迁移到 CredentialService，不再在此处设置密码
                    newStudent.setStatus(1); // 启用状态

                    // 使用统一的机构ID获取逻辑
                    Long institutionId = InstitutionUtil.getEffectiveInstitutionId(institutionService, "为导入学生设置");
                    newStudent.setInstitutionId(institutionId);

                    baseMapper.insert(newStudent);
                    log.debug("成功导入学生[{}]，手机号：{}，代理商：{}", studentName, phone, agentCode);
                }

                successCount++;

            } catch (Exception e) {
                log.error("导入数据出错：{}", line, e);
                String studentName = line.substring(0, Math.min(line.length(), 50));
                failures.add(StudentBatchImportResp.ImportFailureDetail.builder()
                    .studentName(studentName)
                    .reason("处理异常：" + e.getMessage())
                    .build());
            }
        }

        log.info("批量导入完成，成功：{}，失败：{}，警告：{}", successCount, failures.size(), warnings.size());

        return StudentBatchImportResp.builder()
            .successCount(successCount)
            .failureCount(failures.size())
            .failures(failures)
            .warningCount(warnings.size())
            .warnings(warnings)
            .build();
    }

    /**
     * 将 StudentDO 转换为 StudentResp
     *
     * @param entity StudentDO 实体
     * @return StudentResp 响应对象
     */
    private StudentResp convert(StudentDO entity) {
        if (entity == null) {
            return null;
        }
        StudentResp resp = new StudentResp();
        BeanUtils.copyProperties(entity, resp);
        return resp;
    }

    @Override
    public StudentDO getByOpenid(String openid) {
        if (StrUtil.isBlank(openid)) {
            return null;
        }
        LambdaQueryWrapper<StudentDO> wrapper = Wrappers.<StudentDO>lambdaQuery();
        wrapper.eq(StudentDO::getOpenid, openid);
        return this.getOne(wrapper);
    }

    @Override
    public StudentDO getByPhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return null;
        }
        LambdaQueryWrapper<StudentDO> wrapper = Wrappers.<StudentDO>lambdaQuery();
        wrapper.eq(StudentDO::getPhone, phone);
        return this.getOne(wrapper);
    }

    @Override
    public StudentDO getById(Long id) {
        if (id == null) {
            return null;
        }
        return baseMapper.selectById(id);
    }

    @Override
    public boolean saveStudent(StudentDO student) {
        return this.save(student);
    }

    @Override
    public boolean updateStudent(StudentDO student) {
        return this.updateById(student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStudentNameAndSyncClassin(Long studentId, String newName) {
        try {
            // 1. 参数校验
            if (studentId == null) {
                log.error("学生ID不能为空");
                return false;
            }
            if (StrUtil.isBlank(newName)) {
                log.error("新姓名不能为空");
                return false;
            }

            // 2. 查询学生信息
            StudentDO student = this.getById(studentId);
            if (student == null) {
                log.error("学生不存在，ID: {}", studentId);
                return false;
            }

            // 3. 更新本地学生姓名
            String oldName = student.getName();
            student.setName(newName);
            boolean updateResult = this.updateById(student);
            if (!updateResult) {
                log.error("更新学生姓名失败，ID: {}", studentId);
                return false;
            }

            log.info("本地更新学生姓名成功: ID={}, oldName={}, newName={}", studentId, oldName, newName);

            // 4. 同步到ClassIn（如果学生已关联ClassIn账号）
            try {
                // 获取学生的ClassIn用户信息
                ClassinUserDO classinUser = classinUserService
                    .getByMemberIdAndUserType(studentId, ClassinConstants.USER_TYPE_STUDENT);

                if (classinUser != null && StrUtil.isNotBlank(classinUser.getClassinUid())) {
                    // 获取机构ID（从ClassIn用户记录中获取）
                    Long institutionId = classinUser.getClassinInstitutionId();
                    if (institutionId != null) {
                        // 调用ClassIn API更新学生姓名
                        classinClient.editSchoolStudent(classinUser.getClassinUid(), newName, institutionId);
                        log.info("ClassIn同步学生姓名成功: studentId={}, classinUid={}, newName={}", studentId, classinUser
                            .getClassinUid(), newName);
                    } else {
                        log.warn("学生关联的ClassIn用户缺少机构ID，无法同步到ClassIn: studentId={}", studentId);
                    }
                } else {
                    log.info("学生未关联ClassIn账号，跳过ClassIn同步: studentId={}", studentId);
                }
            } catch (Exception e) {
                // ClassIn同步失败不影响本地更新的成功
                log.error("同步学生姓名到ClassIn失败，但本地更新成功: studentId={}, newName={}, error={}", studentId, newName, e
                    .getMessage());
            }

            return true;
        } catch (Exception e) {
            log.error("更新学生姓名并同步ClassIn失败: studentId={}, newName={}, error={}", studentId, newName, e.getMessage(), e);
            return false;
        }
    }

    private static final DateTimeFormatter STATS_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter STATS_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public StudentStatsResp getStats(Long studentId) {
        if (studentId == null) {
            return StudentStatsResp.builder()
                .remaining(0)
                .pending(0)
                .completed(0)
                .fixedCount(0)
                .lowBalance(false)
                .build();
        }

        // 1. 剩余课程：edu_account 中该学生所有启用状态的账户的 balance 之和（且未过期）
        // 只统计 account_type 为 PAID 和 GIFT 的账户
        LocalDate today = LocalDate.now();
        List<AccountDO> accounts = accountMapper.selectList(new LambdaQueryWrapper<AccountDO>()
            .eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getStatus, 1)
            .in(AccountDO::getAccountType, "PAID", "GIFT"));
        int remaining = 0;
        for (AccountDO account : accounts) {
            // 检查是否过期：有到期日期且已过期的账户不计入
            if (account.getExpireDate() != null && account.getExpireDate().isBefore(today)) {
                continue;
            }
            BigDecimal bal = account.getBalance();
            if (bal != null) {
                remaining += bal.intValue();
            }
        }

        // 2. 按当前时间拆分预约为"待上 / 已完成"
        LocalDateTime now = LocalDateTime.now();
        String todayStr = now.format(STATS_DATE_FMT);
        String timeNow = now.format(STATS_TIME_FMT);
        List<BookingDO> bookings = bookingMapper.selectList(new LambdaQueryWrapper<BookingDO>()
            .eq(BookingDO::getStudentId, studentId)
            .eq(BookingDO::getStatus, 1)
            .select(BookingDO::getSlotDate, BookingDO::getSlotTime));
        int pending = 0;
        int completed = 0;
        for (BookingDO b : bookings) {
            String d = b.getSlotDate();
            String t = b.getSlotTime();
            if (StrUtil.isBlank(d) || StrUtil.isBlank(t)) {
                continue;
            }
            // 字符串比较即可：YYYYMMDD 和 HH:mm 都是定长可比
            boolean isFuture = d.compareTo(todayStr) > 0 || (d.equals(todayStr) && t.compareTo(timeNow) > 0);
            if (isFuture) {
                pending++;
            } else {
                completed++;
            }
        }

        // 3. 固定课数量：edu_fixed_booking 启用状态下该学生的记录数
        Long fixedCountLong = fixedBookingMapper.selectCount(new LambdaQueryWrapper<FixedBookingDO>()
            .eq(FixedBookingDO::getStudentId, studentId)
            .eq(FixedBookingDO::getStatus, 1));
        int fixedCount = fixedCountLong == null ? 0 : fixedCountLong.intValue();

        // 剩余课时 < 固定课数 时触发预警
        boolean lowBalance = fixedCount > 0 && remaining < fixedCount;

        return StudentStatsResp.builder()
            .remaining(remaining)
            .pending(pending)
            .completed(completed)
            .fixedCount(fixedCount)
            .lowBalance(lowBalance)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStudentInfo(Long studentId, StudentUpdateReq req) {
        StudentDO student = baseMapper.selectById(studentId);
        if (student == null) {
            throw new IllegalArgumentException("学生不存在");
        }

        boolean needUpdate = false;

        // 更新昵称到 name 字段
        if (StringUtils.hasText(req.getNickname()) && !req.getNickname().equals(student.getName())) {
            student.setName(req.getNickname());
            needUpdate = true;
        }

        // 更新头像
        if (StringUtils.hasText(req.getAvatar()) && !req.getAvatar().equals(student.getAvatar())) {
            student.setAvatar(req.getAvatar());
            needUpdate = true;
        }

        if (needUpdate) {
            baseMapper.updateById(student);
            log.info("更新学生信息成功，studentId={}, nickname={}, avatar={}", studentId, req.getNickname(), req.getAvatar());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjustBalance(Long studentId, StudentAdjustBalanceReq req) {
        // 1. 参数校验
        if (studentId == null) {
            throw new IllegalArgumentException("学生ID不能为空");
        }
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("调整金额必须大于0");
        }
        if (!"INCREASE".equals(req.getType()) && !"DECREASE".equals(req.getType())) {
            throw new IllegalArgumentException("调整类型只能是INCREASE或DECREASE");
        }

        // 2. 查询学生信息
        StudentDO student = baseMapper.selectById(studentId);
        if (student == null) {
            throw new IllegalArgumentException("学生不存在");
        }

        // 3. 查询或创建学生的PAID账户
        AccountDO account = accountMapper.selectOne(Wrappers.lambdaQuery(AccountDO.class)
            .eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getAccountType, "PAID")
            .eq(AccountDO::getStatus, 1)
            .last("LIMIT 1"));

        if (account == null) {
            // 如果不存在PAID账户，创建一个
            account = new AccountDO();
            account.setUserType(UserType.STUDENT.getValue());
            account.setUserId(studentId);
            account.setUserName(student.getName());
            account.setAccountType("PAID");
            account.setBalance(BigDecimal.ZERO);
            account.setStatus(1);
            account.setRemark("付费课时账户");
            accountMapper.insert(account);
            log.info("为学生创建PAID账户，studentId={}, accountId={}", studentId, account.getId());
        }

        // 4. 记录调整前余额
        BigDecimal balanceBefore = account.getBalance();

        // 5. 计算新余额
        BigDecimal newBalance;
        String direction;
        String transType;

        if ("INCREASE".equals(req.getType())) {
            // 充值增加
            newBalance = balanceBefore.add(req.getAmount());
            direction = "C"; // Credit 入账
            transType = TransactionTypeEnum.RECHARGE.getCode(); // 充值类型
        } else {
            // 扣费减少
            if (balanceBefore.compareTo(req.getAmount()) < 0) {
                throw new IllegalArgumentException("当前余额不足，无法扣费");
            }
            newBalance = balanceBefore.subtract(req.getAmount());
            direction = "D"; // Debit 出账
            transType = TransactionTypeEnum.ADJUST.getCode(); // 扣费类型
        }

        // 6. 更新账户余额
        account.setBalance(newBalance);
        accountMapper.updateById(account);

        // 7. 记录交易流水
        TransactionDO transaction = new TransactionDO();
        transaction.setAccountId(account.getId());
        transaction.setUserType(UserType.STUDENT.getValue());
        transaction.setUserId(studentId);
        transaction.setUserName(student.getName());
        transaction.setCardTitle("PAID账户");
        transaction.setTransType(transType);
        transaction.setDirection(direction);
        transaction.setAmount(req.getAmount());
        transaction.setBalance(newBalance);
        transaction.setCashAmount(req.getCashAmount()); // 充值时记录现金金额
        transaction.setRemark(req.getRemark());
        transactionMapper.insert(transaction);

        log.info("学生余额调整成功，studentId={}, type={}, amount={}, balanceBefore={}, balanceAfter={}",
            studentId, req.getType(), req.getAmount(), balanceBefore, newBalance);
    }

    @Override
    public List<TransactionResp> getBalanceRecords(Long studentId) {
        // 查询该学生的所有交易记录，按时间倒序
        List<TransactionDO> transactions = transactionMapper.selectList(
            Wrappers.lambdaQuery(TransactionDO.class)
                .eq(TransactionDO::getUserType, UserType.STUDENT.getValue())
                .eq(TransactionDO::getUserId, studentId)
                .orderByDesc(TransactionDO::getCreateTime)
        );

        // 转换为响应对象
        return transactions.stream().map(this::convertToTransactionResp).collect(Collectors.toList());
    }

    /**
     * 将 TransactionDO 转换为 TransactionResp
     */
    private TransactionResp convertToTransactionResp(TransactionDO transaction) {
        if (transaction == null) {
            return null;
        }
        TransactionResp resp = new TransactionResp();

        // 基础字段
        resp.setId(transaction.getId());
        resp.setCreateTime(transaction.getCreateTime());
        resp.setCreateUser(transaction.getCreateUser());

        // 用户信息
        resp.setUserType(transaction.getUserType());
        resp.setUserId(String.valueOf(transaction.getUserId()));
        resp.setUserName(transaction.getUserName());

        // 卡片信息
        resp.setCardTitle(transaction.getCardTitle());

        // 根据 direction 设置 type 和金额
        // C=Credit 入账/增加，D=Debit 出账/减少
        if ("C".equals(transaction.getDirection())) {
            resp.setType("INCREASE");
            resp.setCreditAmount(transaction.getAmount());
            resp.setDebitAmount(BigDecimal.ZERO);
        } else {
            resp.setType("DECREASE");
            resp.setDebitAmount(transaction.getAmount());
            resp.setCreditAmount(BigDecimal.ZERO);
        }

        // 余额快照 - TransactionDO.balance 是操作后余额
        resp.setAfterAmount(transaction.getBalance());
        // 计算操作前余额
        if ("C".equals(transaction.getDirection())) {
            resp.setBeforeAmount(transaction.getBalance().subtract(transaction.getAmount()));
        } else {
            resp.setBeforeAmount(transaction.getBalance().add(transaction.getAmount()));
        }

        // 备注和操作人
        resp.setRemark(transaction.getRemark());
        // 操作人姓名需要从createUserString获取，这里暂时留空，由前端通过crane4j自动填充
        resp.setOperatorName(transaction.getCreateUser() != null ? String.valueOf(transaction.getCreateUser()) : null);

        return resp;
    }
}