-- M2：论文英文全文检索索引
-- 说明：openGauss 的 simple 解析器不切分中文，中文搜索用 ILIKE + 关键词表；
--       英文标题/摘要用 to_tsvector + GIN 索引。
CREATE INDEX IF NOT EXISTS idx_papers_fts_en
    ON papers
    USING gin (to_tsvector('simple',
        coalesce(title_en, '') || ' ' || coalesce(abstract_en, '')));
