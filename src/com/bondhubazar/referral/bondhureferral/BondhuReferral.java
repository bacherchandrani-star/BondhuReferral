
package com.bondhubazar.referral.bondhureferral;

// Android Handler এবং Thread
import android.os.Handler;
import android.os.Looper;

// Network
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

// JSON
import org.json.JSONObject;

// Java utilities
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// App Inventor imports
import com.google.appinventor.components.annotations.*;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.*;

@Extension
@DesignerComponent(
    version = 1,
    description = "Bondhu Bazar Referral and Commission Extension",
    category = ComponentCategory.EXTENSION,
    nonVisible = true,
    iconName = "images/extension.png"
)
@SimpleObject(external = true)
public class BondhuReferral extends AndroidNonvisibleComponent {

    // Main thread handler
    private final Handler mainHandler =
        new Handler(Looper.getMainLooper());

    // Background network thread
    private final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    // Supabase configuration
    private String supabaseUrl = "";
    private String anonKey = "";
    private String accessToken = "";

    // Constructor
    public BondhuReferral(ComponentContainer container) {
        super(container.$form());
    }

    // ----------------------------------
    // 1. SUPABASE CONFIGURATION
    // ----------------------------------

    @SimpleFunction(description = "Set Supabase URL, Anon Key and User Access Token")
    public void Initialize(
        String url,
        String key,
        String token
    ) {
        supabaseUrl = url.trim().replaceAll("/+$", "");
        anonKey = key.trim();
        accessToken = token.trim();

        RequestCompleted(
            "Initialize",
            true,
            "Supabase configuration saved"
        );
    }

    @SimpleFunction(description = "Update Supabase Auth Access Token")
    public void SetAccessToken(String token) {
        accessToken = token.trim();

        RequestCompleted(
            "SetAccessToken",
            true,
            "Access token updated"
        );
    }

    // ----------------------------------
    // 2. COMMON RPC REQUEST
    // ----------------------------------

    private void callRPC(
        final String functionName,
        final JSONObject params
    ) {

        if (supabaseUrl.isEmpty() ||
            anonKey.isEmpty() ||
            accessToken.isEmpty()) {

            RequestCompleted(
                functionName,
                false,
                "Initialize Supabase and set a valid Access Token first"
            );
            return;
        }

        executor.execute(new Runnable() {
            @Override
            public void run() {

                HttpURLConnection connection = null;

                try {

                    URL url = new URL(
                        supabaseUrl + "/rest/v1/rpc/" + functionName
                    );

                    connection = (HttpURLConnection)
                        url.openConnection();

                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(20000);
                    connection.setDoOutput(true);

                    connection.setRequestProperty(
                        "apikey", anonKey
                    );

                    connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + accessToken
                    );

                    connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                    );

                    connection.setRequestProperty(
                        "Accept",
                        "application/json"
                    );

                    byte[] body = params.toString()
                        .getBytes("UTF-8");

                    OutputStream output =
                        connection.getOutputStream();

                    output.write(body);
                    output.flush();
                    output.close();

                    int status = connection.getResponseCode();

                    InputStream input;

                    if (status >= 200 && status < 300) {
                        input = connection.getInputStream();
                    } else {
                        input = connection.getErrorStream();
                    }

                    String response = readStream(input);

                    final boolean success =
                        status >= 200 && status < 300;

                    final String result = response;

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            RequestCompleted(
                                functionName,
                                success,
                                result
                            );
                        }
                    });

                } catch (final Exception e) {

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            RequestCompleted(
                                functionName,
                                false,
                                e.getMessage() == null
                                    ? "Network Error"
                                    : e.getMessage()
                            );
                        }
                    });

                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        });
    }

    // Read server response
    private String readStream(InputStream input)
        throws IOException {

        if (input == null) {
            return "";
        }

        ByteArrayOutputStream buffer =
            new ByteArrayOutputStream();

        byte[] data = new byte[4096];

        int count;

        while ((count = input.read(data)) != -1) {
            buffer.write(data, 0, count);
        }

        input.close();

        return buffer.toString("UTF-8");
    }

    // Empty JSON parameters
    private JSONObject emptyParams() {
        return new JSONObject();
    }

    // ----------------------------------
    // 3. REFERRAL ID MANAGEMENT
    // ----------------------------------

    @SimpleFunction(description = "Generate Referral ID for logged-in user")
    public void GenerateReferralID() {
        callRPC(
            "generate_referral_id",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get own Referral ID")
    public void GetMyReferralID() {
        callRPC(
            "get_my_referral_id",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Validate Referral ID")
    public void ValidateReferralID(String referralID) {

        try {
            JSONObject params = new JSONObject();

            params.put("p_referral_code", referralID);

            callRPC(
                "validate_referral_id",
                params
            );

        } catch (Exception e) {
            RequestCompleted(
                "ValidateReferralID",
                false,
                e.getMessage()
            );
        }
    }

    @SimpleFunction(description = "Apply another user's Referral ID")
    public void ApplyReferralID(String referralID) {

        try {
            JSONObject params = new JSONObject();

            params.put("p_referral_code", referralID);

            callRPC(
                "apply_referral_id",
                params
            );

        } catch (Exception e) {
            RequestCompleted(
                "ApplyReferralID",
                false,
                e.getMessage()
            );
        }
    }

    @SimpleFunction(description = "Check whether current user has applied a Referral ID")
    public void CheckReferralApplied() {
        callRPC(
            "check_referral_applied",
            emptyParams()
        );
    }

    // ----------------------------------
    // 4. REFERRAL LIST
    // ----------------------------------

    @SimpleFunction(description = "Get all referrals of logged-in user")
    public void GetReferralList() {
        callRPC(
            "get_referral_list",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get total referral count")
    public void GetReferralCount() {
        callRPC(
            "get_referral_count",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get referral details by User ID")
    public void GetReferralDetails(String userID) {

        try {
            JSONObject params = new JSONObject();

            params.put("p_user_id", userID);

            callRPC(
                "get_referral_details",
                params
            );

        } catch (Exception e) {
            RequestCompleted(
                "GetReferralDetails",
                false,
                e.getMessage()
            );
        }
    }

    // ----------------------------------
    // 5. COMMISSION MANAGEMENT
    // ----------------------------------

    @SimpleFunction(description = "Get total earned commission")
    public void GetTotalCommission() {
        callRPC(
            "get_total_commission",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get available commission balance")
    public void GetAvailableCommission() {
        callRPC(
            "get_available_commission",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get total referral purchase amount")
    public void GetTotalReferralPurchase() {
        callRPC(
            "get_total_referral_purchase",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get commission history")
    public void GetCommissionHistory() {
        callRPC(
            "get_commission_history",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get weekly commission report")
    public void GetWeeklyCommission() {
        callRPC(
            "get_weekly_commission",
            emptyParams()
        );
    }

    // ----------------------------------
    // 6. WALLET MANAGEMENT
    // ----------------------------------

    @SimpleFunction(description = "Get wallet balance")
    public void GetWalletBalance() {
        callRPC(
            "get_wallet_balance",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get total earned amount")
    public void GetTotalEarned() {
        callRPC(
            "get_total_earned",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get withdrawn amount")
    public void GetWithdrawnAmount() {
        callRPC(
            "get_withdrawn_amount",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Request withdrawal")
    public void RequestWithdrawal(double amount) {

        try {

            JSONObject params = new JSONObject();

            params.put("p_amount", amount);

            callRPC(
                "request_withdrawal",
                params
            );

        } catch (Exception e) {

            RequestCompleted(
                "RequestWithdrawal",
                false,
                e.getMessage()
            );
        }
    }

    @SimpleFunction(description = "Get withdrawal history")
    public void GetWithdrawalHistory() {
        callRPC(
            "get_withdrawal_history",
            emptyParams()
        );
    }

    // ----------------------------------
    // 7. ADMIN CONTROLS
    // ----------------------------------

    @SimpleFunction(description = "Enable referral commission - Admin only")
    public void EnableCommission() {
        callRPC(
            "admin_enable_commission",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Disable referral commission - Admin only")
    public void DisableCommission() {
        callRPC(
            "admin_disable_commission",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Set global commission percentage - Admin only")
    public void SetCommissionPercent(double percent) {

        try {

            JSONObject params = new JSONObject();

            params.put("p_percent", percent);

            callRPC(
                "admin_set_commission_percent",
                params
            );

        } catch (Exception e) {

            RequestCompleted(
                "SetCommissionPercent",
                false,
                e.getMessage()
            );
        }
    }

    @SimpleFunction(description = "Get all referral users - Admin only")
    public void GetAllReferralUsers() {
        callRPC(
            "admin_get_all_referral_users",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Get all commission reports - Admin only")
    public void GetAllCommissionReport() {
        callRPC(
            "admin_get_all_commission_report",
            emptyParams()
        );
    }

    @SimpleFunction(description = "Approve withdrawal - Admin only")
    public void ApproveWithdrawal(String withdrawalID) {

        try {

            JSONObject params = new JSONObject();

            params.put("p_withdrawal_id", withdrawalID);

            callRPC(
                "admin_approve_withdrawal",
                params
            );

        } catch (Exception e) {

            RequestCompleted(
                "ApproveWithdrawal",
                false,
                e.getMessage()
            );
        }
    }

    @SimpleFunction(description = "Reject withdrawal - Admin only")
    public void RejectWithdrawal(
        String withdrawalID,
        String reason
    ) {

        try {

            JSONObject params = new JSONObject();

            params.put("p_withdrawal_id", withdrawalID);
            params.put("p_reason", reason);

            callRPC(
                "admin_reject_withdrawal",
                params
            );

        } catch (Exception e) {

            RequestCompleted(
                "RejectWithdrawal",
                false,
                e.getMessage()
            );
        }
    }

    // ----------------------------------
    // 8. COMMON RESPONSE EVENT
    // ----------------------------------

    @SimpleEvent(description = "Fires when any Referral request completes")
    public void RequestCompleted(
        String functionName,
        boolean success,
        String response
    ) {
        EventDispatcher.dispatchEvent(
            this,
            "RequestCompleted",
            functionName,
            success,
            response
        );
    }
}
