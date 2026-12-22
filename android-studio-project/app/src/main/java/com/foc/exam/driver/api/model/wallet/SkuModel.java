package com.foc.exam.driver.api.model.wallet;

import com.google.gson.annotations.SerializedName;

public class SkuModel {

	@SerializedName("price")
	public String price;

	@SerializedName("description")
	public String description;

	@SerializedName("id")
	public String id;

	@SerializedName("title")
	public String title;

	@SerializedName("isBestValue")
	public boolean isBestValue;

	public SkuModel(String id, String title) {
		this.id = id;
		this.title = title;
	}
}