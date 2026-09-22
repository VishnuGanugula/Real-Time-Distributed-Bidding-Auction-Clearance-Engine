package com.klef.soa.sdp.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/payment")
public class PaymentController 
{
	@GetMapping("/")
	public String home() 
	{
		return "Payment Service Project";
	}

}
