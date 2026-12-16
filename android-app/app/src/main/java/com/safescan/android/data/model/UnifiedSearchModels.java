package com.safescan.android.data.model;

import java.io.Serializable;
import java.util.List;

public class UnifiedSearchModels {

    public static class UnifiedSearchResponse implements Serializable {
        public String query;
        public boolean complete;
        public List<UnifiedSearchResultItem> results;
    }

    public static class UnifiedSearchResultItem implements Serializable {
        public String source; // "QR" or "MANUAL"
        public String sourceRecordId;
        public String upiId;
        public String receiverName;
        public String phoneNumber;
        public long reportCount;
        public String riskLevel;
        public String status;
    }
}