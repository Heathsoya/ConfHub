-- M2：每篇论文只能有一个正文主文件
CREATE UNIQUE INDEX IF NOT EXISTS uk_paper_main_file
    ON paper_files (paper_id)
    WHERE file_type = 'MAIN';
