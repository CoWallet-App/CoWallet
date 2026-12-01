package com.ptuddd.cowallet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.ptuddd.cowallet.group.debt.DebtSimplifier;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DebtSimplifierTest {

    @Test
    public void simplify_threePeople_minimizesTransfers() {
        Map<String, Long> balances = new HashMap<>();
        balances.put("An", 200_000L);     // được nhận 200k
        balances.put("Binh", -120_000L);  // nợ 120k
        balances.put("Chi", -80_000L);    // nợ 80k

        List<DebtSimplifier.TransferSuggestion> result = DebtSimplifier.simplify(balances);

        assertEquals(2, result.size());
        long totalTransferred = 0;
        for (DebtSimplifier.TransferSuggestion s : result) {
            assertEquals("An", s.toUserId);
            totalTransferred += s.amount;
        }
        assertEquals(200_000L, totalTransferred);
    }

    @Test
    public void simplify_allSettled_returnsEmptyList() {
        Map<String, Long> balances = new HashMap<>();
        balances.put("An", 0L);
        balances.put("Binh", 0L);

        assertTrue(DebtSimplifier.simplify(balances).isEmpty());
    }
}
