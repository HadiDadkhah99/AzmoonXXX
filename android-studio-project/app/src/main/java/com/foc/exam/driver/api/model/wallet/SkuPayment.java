package com.foc.exam.driver.api.model.wallet;

import com.google.gson.annotations.SerializedName;

public class SkuPayment {

        @SerializedName("id")
        public long id;
        @SerializedName("name")
        public String name;
        @SerializedName("amount")
        public String amount;
        @SerializedName("sku")
        public String sku;

        public SkuPayment(String sku) {
            this(sku, null);
        }

        public SkuPayment(String sku, String name) {
            this.sku = sku;
            this.name = name;
        }
    }