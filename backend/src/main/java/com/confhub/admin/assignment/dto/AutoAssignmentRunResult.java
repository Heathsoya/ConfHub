package com.confhub.admin.assignment.dto;

/**
 * 一次自动分配运行的结果，用于管理端“立即执行”反馈和日志。
 */
public record AutoAssignmentRunResult(int papersScanned,
                                      int roundsCreated,
                                      int assignmentsCreated,
                                      int published,
                                      int shortages,
                                      int skipped,
                                      String message) {
}
