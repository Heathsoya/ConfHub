package com.confhub.paper.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.notification.service.NotificationService;
import com.confhub.paper.dao.AuthorAffiliationDao;
import com.confhub.paper.dao.PaperAuthorDao;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperFileDao;
import com.confhub.paper.dao.PaperKeywordDao;
import com.confhub.paper.dao.PaperStatusHistoryDao;
import com.confhub.paper.dao.PaperTypeDao;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperListItemResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.dto.PaperTypeResponse;
import com.confhub.paper.model.AuthorAffiliation;
import com.confhub.paper.model.Paper;
import com.confhub.paper.model.PaperAuthor;
import com.confhub.paper.model.PaperFile;
import com.confhub.paper.model.PaperKeyword;
import com.confhub.paper.storage.PaperFileStorage;
import com.confhub.review.dao.ReviewAssignmentDao;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class PaperService {

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_REVISION_REQUESTED = "REVISION_REQUESTED";
    private static final String STATUS_SUBMITTED = "SUBMITTED";
    private static final int MAX_KEYWORDS = 5;
    private static final String PAPER_NO_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PAPER_NO_LENGTH = 6;

    private final JdbcHelper jdbcHelper;
    private final PaperDao paperDao;
    private final PaperAuthorDao paperAuthorDao;
    private final AuthorAffiliationDao authorAffiliationDao;
    private final PaperKeywordDao paperKeywordDao;
    private final PaperFileDao paperFileDao;
    private final PaperStatusHistoryDao paperStatusHistoryDao;
    private final PaperTypeDao paperTypeDao;
    private final PaperFileStorage paperFileStorage;
    private final ReviewAssignmentDao reviewAssignmentDao;
    private final NotificationService notificationService;
    private final SecureRandom random = new SecureRandom();

    public PaperService(JdbcHelper jdbcHelper,
                        PaperDao paperDao,
                        PaperAuthorDao paperAuthorDao,
                        AuthorAffiliationDao authorAffiliationDao,
                        PaperKeywordDao paperKeywordDao,
                        PaperFileDao paperFileDao,
                        PaperStatusHistoryDao paperStatusHistoryDao,
                        PaperTypeDao paperTypeDao,
                        PaperFileStorage paperFileStorage,
                        ReviewAssignmentDao reviewAssignmentDao,
                        NotificationService notificationService) {
        this.jdbcHelper = jdbcHelper;
        this.paperDao = paperDao;
        this.paperAuthorDao = paperAuthorDao;
        this.authorAffiliationDao = authorAffiliationDao;
        this.paperKeywordDao = paperKeywordDao;
        this.paperFileDao = paperFileDao;
        this.paperStatusHistoryDao = paperStatusHistoryDao;
        this.paperTypeDao = paperTypeDao;
        this.paperFileStorage = paperFileStorage;
        this.reviewAssignmentDao = reviewAssignmentDao;
        this.notificationService = notificationService;
    }

    public List<PaperTypeResponse> listTypes() {
        return jdbcHelper.withConnection(paperTypeDao::findActive);
    }

    public List<PaperListItemResponse> list(long userId, String query, String status) {
        return jdbcHelper.withConnection(
                connection -> paperDao.findBySubmitter(connection, userId, query, status));
    }

    public PaperDetailResponse getDetail(long userId, long paperId) {
        return jdbcHelper.withConnection(connection -> {
            PaperDetailResponse detail = paperDao.findDetailBase(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            return loadDetail(connection, detail);
        });
    }

    /**
     * 管理员查看任意论文详情；权限由 Controller 的 @RequireRole("ADMIN") 保证。
     */
    public PaperDetailResponse getDetailForAdmin(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            PaperDetailResponse detail = paperDao.findDetailBaseById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            return loadDetail(connection, detail);
        });
    }

    /**
     * 评审专家查看被分配论文的详情；权限校验在 Service，详情装配复用 loadDetail。
     */
    public PaperDetailResponse getDetailForReviewer(long reviewerId, long paperId) {
        return jdbcHelper.withConnection(connection -> {
            if (!reviewAssignmentDao.existsForReviewer(connection, paperId, reviewerId)) {
                throw new BusinessException(403, "无权查看该论文");
            }
            PaperDetailResponse detail = paperDao.findDetailBaseById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            return loadDetail(connection, detail);
        });
    }

    public PaperDetailResponse createDraft(long userId, PaperSaveRequest request) {
        List<AuthorDraft> authors = buildAuthors(request);
        List<PaperKeyword> keywords = buildKeywords(request.getKeywords());

        for (int attempt = 0; attempt < 8; attempt++) {
            String paperNo = generatePaperNo();
            try {
                long paperId = jdbcHelper.inTransaction(connection -> {
                    String typeCode = normalizeType(request.getTypeCode());
                    requireType(connection, typeCode);

                    Paper paper = new Paper();
                    paper.setPaperNo(paperNo);
                    paper.setSubmitterId(userId);
                    paper.setTypeCode(typeCode);
                    // 草稿允许为空：null/空白统一转成 NULL 存库
                    paper.setTitleZh(trimToNull(request.getTitleZh()));
                    paper.setTitleEn(trimToNull(request.getTitleEn()));
                    paper.setAbstractZh(trimToNull(request.getAbstractZh()));
                    paper.setAbstractEn(trimToNull(request.getAbstractEn()));
                    paper.setStatus(STATUS_DRAFT);

                    long id = paperDao.insert(connection, paper);
                    insertAuthors(connection, id, authors);
                    insertKeywords(connection, id, keywords);
                    return id;
                });
                return getDetail(userId, paperId);
            } catch (DataAccessException e) {
                if (SqlErrors.isUniqueViolation(e) && attempt < 7) {
                    continue;
                }
                throw uniqueConflict(e);
            }
        }
        throw new BusinessException(500, "生成论文编号失败，请重试");
    }

    public PaperDetailResponse updateDraft(long userId, long paperId, PaperSaveRequest request) {
        List<AuthorDraft> authors = buildAuthors(request);
        List<PaperKeyword> keywords = buildKeywords(request.getKeywords());

        jdbcHelper.inTransaction(connection -> {
            Paper existing = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            if (!STATUS_DRAFT.equals(existing.getStatus())) {
                throw new BusinessException(409, "只有草稿可以修改");
            }

            String typeCode = normalizeType(request.getTypeCode());
            requireType(connection, typeCode);
            existing.setTypeCode(typeCode);
            existing.setTitleZh(trimToNull(request.getTitleZh()));
            existing.setTitleEn(trimToNull(request.getTitleEn()));
            existing.setAbstractZh(trimToNull(request.getAbstractZh()));
            existing.setAbstractEn(trimToNull(request.getAbstractEn()));

            int updated = paperDao.updateDraft(connection, existing, userId);
            if (updated == 0) {
                throw new BusinessException(409, "论文状态已变化，请刷新后重试");
            }

            paperAuthorDao.deleteByPaper(connection, paperId);
            paperKeywordDao.deleteByPaper(connection, paperId);
            insertAuthors(connection, paperId, authors);
            insertKeywords(connection, paperId, keywords);
            return null;
        });

        return getDetail(userId, paperId);
    }

    public void deleteDraft(long userId, long paperId) {
        jdbcHelper.inTransaction(connection -> {
            Paper existing = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            if (!STATUS_DRAFT.equals(existing.getStatus())) {
                throw new BusinessException(409, "只有草稿可以删除");
            }
            if (paperDao.deleteDraft(connection, paperId, userId) == 0) {
                throw new BusinessException(409, "删除失败，请刷新后重试");
            }
            return null;
        });

        paperFileStorage.deletePaperDirectory(paperId);
    }

    public PaperDetailResponse submit(long userId, long paperId) {
        try {
            jdbcHelper.inTransaction(connection -> {
                Paper existing = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                        .orElseThrow(() -> new BusinessException(404, "论文不存在"));
                String fromStatus = existing.getStatus();
                boolean revision = STATUS_REVISION_REQUESTED.equals(fromStatus);
                if (!STATUS_DRAFT.equals(fromStatus) && !revision) {
                    throw new BusinessException(409, "只有草稿或待提交修改稿的论文可以提交");
                }
                validateSubmission(connection, existing);

                int updated = paperDao.updateStatusFrom(
                        connection, paperId, userId, fromStatus, STATUS_SUBMITTED);
                if (updated == 0) {
                    throw new BusinessException(409, "提交失败，请刷新后重试");
                }
                paperStatusHistoryDao.insert(
                        connection, paperId, fromStatus, STATUS_SUBMITTED, userId,
                        revision ? "作者提交修改稿" : "作者提交送审");
                notificationService.notify(connection, userId,
                        NotificationService.PAPER_SUBMITTED,
                        revision ? "修改稿已提交" : "论文已提交送审",
                        "论文 " + existing.getPaperNo() +
                                (revision ? " 的修改稿已提交。" : " 已提交送审。"),
                        NotificationService.RELATED_PAPER, paperId);
                notificationService.notifyAdmins(connection,
                        NotificationService.PAPER_SUBMITTED,
                        revision ? "修改稿待安排评审" : "新论文待分配",
                        "论文 " + existing.getPaperNo() +
                                (revision ? " 的修改稿已提交，请安排下一轮评审。"
                                        : " 已提交送审，请创建评审方案。"),
                        NotificationService.RELATED_PAPER, paperId);
                return null;
            });
        } catch (DataAccessException e) {
            String message = SqlErrors.rootMessage(e);
            if (message != null
                    && (message.contains("论文") || message.contains("关键词")
                    || message.contains("作者") || message.contains("通讯"))) {
                throw new BusinessException(400, message);
            }
            throw e;
        }
        return getDetail(userId, paperId);
    }

    /**
     * 提交前的友好预检。
     * 草稿允许标题/摘要/关键词不完整，提交时才要求齐全；
     * 数据库触发器 validate_paper_submission 是最后一道防线。
     */
    private void validateSubmission(Connection connection, Paper paper) throws SQLException {
        if (isBlank(paper.getTitleZh()) || isBlank(paper.getTitleEn())
                || isBlank(paper.getAbstractZh()) || isBlank(paper.getAbstractEn())) {
            throw new BusinessException(400, "提交前请填写完整的中英文标题和摘要");
        }

        if (paperFileDao.findMainByPaper(connection, paper.getId()).isEmpty()) {
            throw new BusinessException(400, "请先上传论文正文文件");
        }

        List<PaperKeyword> keywords = paperKeywordDao.findByPaper(connection, paper.getId());
        if (keywords.size() < 3 || keywords.size() > 5) {
            throw new BusinessException(400,
                    "提交前需要 3-5 个关键词，当前为 " + keywords.size() + " 个");
        }
        for (PaperKeyword keyword : keywords) {
            if (isBlank(keyword.getKeywordZh()) || isBlank(keyword.getKeywordEn())) {
                throw new BusinessException(400, "每个关键词都必须同时填写中英文");
            }
        }

        List<PaperAuthor> authors = paperAuthorDao.findByPaper(connection, paper.getId());
        if (authors.isEmpty()) {
            throw new BusinessException(400, "提交前至少需要一位作者");
        }
        boolean hasCorresponding = false;
        for (PaperAuthor author : authors) {
            if (author.isCorresponding()) {
                hasCorresponding = true;
                break;
            }
        }
        if (!hasCorresponding) {
            throw new BusinessException(400, "提交前至少需要一位通讯作者");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private PaperDetailResponse loadDetail(Connection connection, PaperDetailResponse detail)
            throws SQLException {
        long paperId = detail.getId();

        List<PaperAuthor> authors = paperAuthorDao.findByPaper(connection, paperId);
        List<AuthorAffiliation> affiliations = authorAffiliationDao.findByPaper(connection, paperId);
        Map<Long, List<AuthorAffiliation>> affiliationsByAuthor = new HashMap<>();
        for (AuthorAffiliation affiliation : affiliations) {
            affiliationsByAuthor.computeIfAbsent(affiliation.getPaperAuthorId(), key -> new ArrayList<>())
                    .add(affiliation);
        }

        List<PaperDetailResponse.Author> authorResponses = new ArrayList<>();
        for (PaperAuthor author : authors) {
            PaperDetailResponse.Author response = new PaperDetailResponse.Author();
            response.setId(author.getId());
            response.setSeqNo(author.getSeqNo());
            response.setName(author.getName());
            response.setNamePinyin(author.getNamePinyin());
            response.setEmail(author.getEmail());
            response.setCoFirst(author.isCoFirst());
            response.setCorresponding(author.isCorresponding());
            response.setCorrespondingOrder(author.getCorrespondingOrder());

            List<PaperDetailResponse.Affiliation> affiliationResponses = new ArrayList<>();
            for (AuthorAffiliation affiliation : affiliationsByAuthor.getOrDefault(author.getId(), List.of())) {
                PaperDetailResponse.Affiliation affiliationResponse = new PaperDetailResponse.Affiliation();
                affiliationResponse.setSeqNo(affiliation.getSeqNo());
                affiliationResponse.setAffiliationName(affiliation.getAffiliationName());
                affiliationResponse.setPostalCode(affiliation.getPostalCode());
                affiliationResponses.add(affiliationResponse);
            }
            response.setAffiliations(affiliationResponses);
            authorResponses.add(response);
        }
        detail.setAuthors(authorResponses);

        List<PaperDetailResponse.Keyword> keywordResponses = new ArrayList<>();
        for (PaperKeyword keyword : paperKeywordDao.findByPaper(connection, paperId)) {
            PaperDetailResponse.Keyword response = new PaperDetailResponse.Keyword();
            response.setSeqNo(keyword.getSeqNo());
            response.setKeywordZh(keyword.getKeywordZh());
            response.setKeywordEn(keyword.getKeywordEn());
            keywordResponses.add(response);
        }
        detail.setKeywords(keywordResponses);

        List<PaperDetailResponse.File> fileResponses = new ArrayList<>();
        for (PaperFile file : paperFileDao.findByPaper(connection, paperId)) {
            PaperDetailResponse.File response = new PaperDetailResponse.File();
            response.setId(file.getId());
            response.setFileType(file.getFileType());
            response.setOriginalName(file.getOriginalName());
            response.setMimeType(file.getMimeType());
            response.setSizeBytes(file.getSizeBytes());
            response.setUploadedAt(file.getUploadedAt());
            fileResponses.add(response);
        }
        detail.setFiles(fileResponses);
        return detail;
    }

    private void insertAuthors(Connection connection, long paperId, List<AuthorDraft> authors)
            throws SQLException {
        for (AuthorDraft draft : authors) {
            PaperAuthor author = draft.author;
            author.setPaperId(paperId);
            long authorId = paperAuthorDao.insert(connection, author);
            for (AuthorAffiliation affiliation : draft.affiliations) {
                affiliation.setPaperAuthorId(authorId);
                authorAffiliationDao.insert(connection, affiliation);
            }
        }
    }

    private void insertKeywords(Connection connection, long paperId, List<PaperKeyword> keywords)
            throws SQLException {
        for (PaperKeyword keyword : keywords) {
            keyword.setPaperId(paperId);
            paperKeywordDao.insert(connection, keyword);
        }
    }

    private void requireType(Connection connection, String typeCode) throws SQLException {
        if (typeCode == null || !paperTypeDao.existsActive(connection, typeCode)) {
            throw new BusinessException(400, "论文类型不存在");
        }
    }

    private List<AuthorDraft> buildAuthors(PaperSaveRequest request) {
        List<AuthorDraft> drafts = new ArrayList<>();
        List<PaperSaveRequest.Author> authors = request.getAuthors();
        if (authors == null || authors.isEmpty()) {
            return drafts;
        }

        Set<String> correspondingEmails = new HashSet<>();
        Set<Integer> correspondingOrders = new HashSet<>();
        int seq = 1;
        for (PaperSaveRequest.Author input : authors) {
            if (input == null) {
                throw new BusinessException(400, "作者数据不完整");
            }
            String name = trimToNull(input.getName());
            if (name == null) {
                throw new BusinessException(400, "作者姓名不能为空");
            }

            PaperAuthor author = new PaperAuthor();
            author.setSeqNo(seq++);
            author.setName(name);
            author.setNamePinyin(trimToNull(input.getNamePinyin()));
            String email = normalizeEmail(input.getEmail());
            author.setEmail(email);
            author.setCoFirst(Boolean.TRUE.equals(input.getCoFirst()));
            boolean corresponding = Boolean.TRUE.equals(input.getCorresponding());
            author.setCorresponding(corresponding);

            if (corresponding) {
                if (email == null || !email.contains("@")) {
                    throw new BusinessException(400, "通讯作者必须填写有效邮箱");
                }
                Integer order = input.getCorrespondingOrder();
                if (order == null || order < 1) {
                    throw new BusinessException(400, "通讯作者必须填写通讯次序");
                }
                if (!correspondingEmails.add(email)) {
                    throw new BusinessException(400, "不同通讯作者的邮箱不能重复");
                }
                if (!correspondingOrders.add(order)) {
                    throw new BusinessException(400, "通讯作者次序不能重复");
                }
                author.setCorrespondingOrder(order);
            } else {
                author.setCorrespondingOrder(null);
            }

            List<PaperSaveRequest.Affiliation> affiliations = input.getAffiliations();
            if (affiliations == null || affiliations.isEmpty()) {
                throw new BusinessException(400, "每位作者至少需要一个署名单位");
            }

            List<AuthorAffiliation> affiliationModels = new ArrayList<>();
            int affiliationSeq = 1;
            for (PaperSaveRequest.Affiliation inputAffiliation : affiliations) {
                if (inputAffiliation == null) {
                    continue;
                }
                String affiliationName = trimToNull(inputAffiliation.getAffiliationName());
                if (affiliationName == null) {
                    throw new BusinessException(400, "署名单位不能为空");
                }
                AuthorAffiliation affiliation = new AuthorAffiliation();
                affiliation.setSeqNo(affiliationSeq++);
                affiliation.setAffiliationName(affiliationName);
                affiliation.setPostalCode(trimToNull(inputAffiliation.getPostalCode()));
                affiliationModels.add(affiliation);
            }
            if (affiliationModels.isEmpty()) {
                throw new BusinessException(400, "每位作者至少需要一个署名单位");
            }
            drafts.add(new AuthorDraft(author, affiliationModels));
        }
        return drafts;
    }

    private List<PaperKeyword> buildKeywords(List<PaperSaveRequest.Keyword> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        if (inputs.size() > MAX_KEYWORDS) {
            throw new BusinessException(400, "关键词最多 5 个");
        }

        Map<String, PaperKeyword> unique = new LinkedHashMap<>();
        for (PaperSaveRequest.Keyword input : inputs) {
            if (input == null) {
                continue;
            }
            String zh = trimToNull(input.getKeywordZh());
            String en = trimToNull(input.getKeywordEn());
            if (zh == null && en == null) {
                continue;
            }
            if ((zh != null && zh.length() > 100) || (en != null && en.length() > 100)) {
                throw new BusinessException(400, "关键词过长");
            }

            String key = (zh == null ? "" : zh.toLowerCase(Locale.ROOT))
                    + " "
                    + (en == null ? "" : en.toLowerCase(Locale.ROOT));
            if (unique.containsKey(key)) {
                continue;
            }

            PaperKeyword keyword = new PaperKeyword();
            keyword.setKeywordZh(zh);
            keyword.setKeywordEn(en);
            unique.put(key, keyword);
        }

        List<PaperKeyword> keywords = new ArrayList<>(unique.values());
        for (int index = 0; index < keywords.size(); index++) {
            keywords.get(index).setSeqNo(index + 1);
        }
        return keywords;
    }

    private String generatePaperNo() {
        StringBuilder suffix = new StringBuilder(PAPER_NO_LENGTH);
        for (int i = 0; i < PAPER_NO_LENGTH; i++) {
            suffix.append(PAPER_NO_CHARS.charAt(random.nextInt(PAPER_NO_CHARS.length())));
        }
        return "CF-" + Year.now().getValue() + "-" + suffix;
    }

    private String normalizeType(String typeCode) {
        return typeCode == null ? null : typeCode.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BusinessException uniqueConflict(DataAccessException exception) {
        if (SqlErrors.isUniqueViolation(exception)) {
            return new BusinessException(409, "论文编号或作者通讯信息冲突，请重试");
        }
        return new BusinessException(500, "保存论文失败");
    }

    private static final class AuthorDraft {
        private final PaperAuthor author;
        private final List<AuthorAffiliation> affiliations;

        private AuthorDraft(PaperAuthor author, List<AuthorAffiliation> affiliations) {
            this.author = author;
            this.affiliations = affiliations;
        }
    }
}
