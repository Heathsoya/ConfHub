package com.confhub.portal.dto;

/**
 * 公共文件下载需要的元数据：原文件名 + 相对存储路径。
 */
public record ContentFileRef(long id, String fileName, String storedPath) {
}
