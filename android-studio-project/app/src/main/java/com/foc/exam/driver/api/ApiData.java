package com.foc.exam.driver.api;


import com.foc.exam.driver.BuildConfig;

public class ApiData {

    private static final String SERVER = BuildConfig.SERVER;

    public static final String GET_STATUS = SERVER + "getStatus.php";


    public static final String AGREE_PRIVACY_LINK = SERVER + "helper/privacy.html";
    public static final String HELP_LINK = SERVER + "helper/help.html";


    public static final String GET_CAPTCHA = SERVER + "captcha/get.php";


    public static final String GET_USER_NOTIFICATIONS = SERVER + "notification/getMyNotifications.php";
    public static final String GET_USER_DETAIL = SERVER + "getUserDetail.php?token=";
    public static final String GET_MY_TICKETS = SERVER + "ticket/getMyTickets.php";
    public static final String GET_COMMENTS = SERVER + "ticket/getTicketComments.php";
    public static final String SEND_CODE = SERVER + "sendSmsCode.php";
    public static final String SEND_TICKET_COMMENT = SERVER + "ticket/sendTicketComment.php";
    public static final String REQ_NEW_TICKET = SERVER + "ticket/newTicket.php";
    public static final String GET_MY_CREDIT = SERVER + "credit/getMyCredit.php";
    public static final String REQ_DEPOSIT = SERVER + "credit/depositRequest.php";
    public static final String LOGIN = SERVER + "login.php";
    public static final String SECOND_PAYMENT = SERVER + "credit/secondDepositRequest.php";
    public static final String UPDATE_MESSAGE_TOKEN = SERVER + "updateMessageToken.php";
    public static final String GET_DOWNLOADER_STATUS = SERVER + "order/downloaderStatus.php";
    public static final String DOWNLOAD_POST = SERVER + "order/order.php";
    public static final String GET_SHOW_ABLE_AD = SERVER + "ad/getAd.php";
    public static final String SET_SUBMIT_AD = SERVER + "ad/submitAd.php";




}
