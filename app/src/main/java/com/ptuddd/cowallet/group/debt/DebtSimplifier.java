package com.ptuddd.cowallet.group.debt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Thuật toán Tối giản công nợ (group/debt/ — TV3 phụ trách).
 * Đầu vào: Map<userId, netBalance> (dương = được nhận lại, âm = đang nợ).
 * Đầu ra: Danh sách đề xuất thanh toán ít lượt chuyển khoản nhất.
 */
public final class DebtSimplifier {

    public static class TransferSuggestion {
        public final String fromUserId;
        public final String toUserId;
        public final long amount;

        public TransferSuggestion(String fromUserId, String toUserId, long amount) {
            this.fromUserId = fromUserId;
            this.toUserId = toUserId;
            this.amount = amount;
        }
    }

    private static class Node {
        final String userId;
        long amount;

        Node(String userId, long amount) {
            this.userId = userId;
            this.amount = amount;
        }
    }

    private DebtSimplifier() {
    }

    public static List<TransferSuggestion> simplify(Map<String, Long> netBalances) {
        PriorityQueue<Node> debtors = new PriorityQueue<>((a, b) -> Long.compare(b.amount, a.amount));
        PriorityQueue<Node> creditors = new PriorityQueue<>((a, b) -> Long.compare(b.amount, a.amount));

        for (Map.Entry<String, Long> entry : netBalances.entrySet()) {
            long val = entry.getValue() != null ? entry.getValue() : 0L;
            if (val < 0) {
                debtors.add(new Node(entry.getKey(), -val));
            } else if (val > 0) {
                creditors.add(new Node(entry.getKey(), val));
            }
        }

        List<TransferSuggestion> result = new ArrayList<>();
        while (!debtors.isEmpty() && !creditors.isEmpty()) {
            Node debtor = debtors.poll();
            Node creditor = creditors.poll();

            long settled = Math.min(debtor.amount, creditor.amount);
            result.add(new TransferSuggestion(debtor.userId, creditor.userId, settled));

            debtor.amount -= settled;
            creditor.amount -= settled;

            if (debtor.amount > 0) {
                debtors.add(debtor);
            }
            if (creditor.amount > 0) {
                creditors.add(creditor);
            }
        }
        return result;
    }
}
