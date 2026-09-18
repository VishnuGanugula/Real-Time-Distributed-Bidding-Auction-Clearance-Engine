package com.klef.soa.sdp.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payments 
{
	private int id;
	private int auction_id;
	private int winner_id;
	private double amount;
	private String status;
	//payment_date

}
