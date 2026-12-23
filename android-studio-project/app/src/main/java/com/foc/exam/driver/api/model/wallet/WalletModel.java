package com.foc.exam.driver.api.model.wallet;

import java.util.List;
import com.google.gson.annotations.SerializedName;

public class WalletModel{

	@SerializedName("payment_type")
	public String paymentType;

	@SerializedName("active_plan")
	public ActivePlan activePlan;

	@SerializedName("sku_list")
	public List<SkuModel> skuList;

	@SerializedName("message")
	public String message;

	@SerializedName("credit")
	public int credit;

	@SerializedName("status")
	public boolean status;

	@SerializedName("is_trial_active")
	public boolean isTrialActive;
}