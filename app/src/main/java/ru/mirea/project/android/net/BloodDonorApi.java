package ru.mirea.project.android.net;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

import ru.mirea.project.android.model.AnalyticsBloodGroupDto;
import ru.mirea.project.android.model.AnalyticsDynamicsDto;
import ru.mirea.project.android.model.AnalyticsSummaryDto;
import ru.mirea.project.android.model.AnalyticsTagDto;
import ru.mirea.project.android.model.BloodBatchDto;
import ru.mirea.project.android.model.BloodBatchRequest;
import ru.mirea.project.android.model.BloodGroupDto;
import ru.mirea.project.android.model.BloodGroupRequest;
import ru.mirea.project.android.model.BulkRequest;
import ru.mirea.project.android.model.BulkResultDto;
import ru.mirea.project.android.model.ChangePasswordRequest;
import ru.mirea.project.android.model.CreateUserRequest;
import ru.mirea.project.android.model.CreatedUserResponseDto;
import ru.mirea.project.android.model.CsvApplyResponse;
import ru.mirea.project.android.model.CsvPreviewResponse;
import ru.mirea.project.android.model.DonationCreateRequest;
import ru.mirea.project.android.model.DonationDto;
import ru.mirea.project.android.model.DonationRecordRequest;
import ru.mirea.project.android.model.DonationRequestDto;
import ru.mirea.project.android.model.DonationRequestRequest;
import ru.mirea.project.android.model.DonationUpdateRequest;
import ru.mirea.project.android.model.DonorDto;
import ru.mirea.project.android.model.DonorEntityDto;
import ru.mirea.project.android.model.DonorRequest;
import ru.mirea.project.android.model.MedicalExaminationDto;
import ru.mirea.project.android.model.MedicalExaminationAppointmentCreateRequest;
import ru.mirea.project.android.model.MedicalExaminationAppointmentRequestDto;
import ru.mirea.project.android.model.MedicalExaminationRecordRequest;
import ru.mirea.project.android.model.MedicalExaminationRequest;
import ru.mirea.project.android.model.NoteDto;
import ru.mirea.project.android.model.NoteRequest;
import ru.mirea.project.android.model.PageDto;
import ru.mirea.project.android.model.RefreshRequest;
import ru.mirea.project.android.model.RegisterRequest;
import ru.mirea.project.android.model.ResetPasswordResponseDto;
import ru.mirea.project.android.model.TagDto;
import ru.mirea.project.android.model.TagRequest;
import ru.mirea.project.android.model.TokenResponseDto;
import ru.mirea.project.android.model.UpdateUserRequest;
import ru.mirea.project.android.model.UserDto;
import ru.mirea.project.android.model.LoginRequest;
import ru.mirea.project.android.model.AuditDto;

public interface BloodDonorApi {

    @POST("auth/login")
    Call<TokenResponseDto> login(@Body LoginRequest request);

    @POST("auth/register")
    Call<UserDto> register(@Body RegisterRequest request);

    @POST("auth/refresh")
    Call<TokenResponseDto> refresh(@Body RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(
            @Header("Authorization") String authorization,
            @Body RefreshRequest request
    );

    @GET("auth/me")
    Call<UserDto> getCurrentUser(@Header("Authorization") String authorization);

    @POST("auth/password")
    Call<Void> changePassword(
            @Header("Authorization") String authorization,
            @Body ChangePasswordRequest request
    );

    @GET("analytics/summary")
    Call<AnalyticsSummaryDto> getAnalyticsSummary(
            @Header("Authorization") String authorization
    );

    @GET("analytics/tags")
    Call<List<AnalyticsTagDto>> getAnalyticsByTag(
            @Header("Authorization") String authorization
    );

    @GET("analytics/blood-groups")
    Call<List<AnalyticsBloodGroupDto>> getAnalyticsByBloodGroup(
            @Header("Authorization") String authorization
    );

    @GET("analytics/dynamics")
    Call<List<AnalyticsDynamicsDto>> getAnalyticsDynamics(
            @Header("Authorization") String authorization,
            @Query("from") String from,
            @Query("to") String to
    );

    @GET("donations-requests")
    Call<PageDto<DonationRequestDto>> getDonationRequests(
            @Header("Authorization") String authorization,
            @Query("q") String query,
            @Query("status") String status,
            @Query("urgent") Boolean urgent,
            @Query("archived") Boolean archived,
            @Query("priority") String priority,
            @Query("tag") String tag,
            @Query("minVolume") Integer minVolume,
            @Query("maxVolume") Integer maxVolume,
            @Query("sort") String sort,
            @Query("page") Integer page,
            @Query("size") Integer size
    );

    @GET("donations-requests/{id}")
    Call<DonationRequestDto> getDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("donations-requests")
    Call<DonationRequestDto> createDonationRequest(
            @Header("Authorization") String authorization,
            @Body DonationRequestRequest request
    );

    @PUT("donations-requests/{id}")
    Call<DonationRequestDto> updateDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body DonationRequestRequest request
    );

    @DELETE("donations-requests/{id}")
    Call<Void> archiveDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("donations-requests/{id}/restore")
    Call<Void> restoreDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("donations-requests/{id}/approve")
    Call<DonationRequestDto> approveDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("donations-requests/{id}/reject")
    Call<DonationRequestDto> rejectDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @DELETE("donations-requests/{id}/permanent")
    Call<Void> permanentlyDeleteDonationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("donations-requests/bulk")
    Call<BulkResultDto> performBulkOperation(
            @Header("Authorization") String authorization,
            @Body BulkRequest request
    );

    @GET("donations-requests/{id}/notes")
    Call<List<NoteDto>> getNotes(
            @Header("Authorization") String authorization,
            @Path("id") String donationRequestId
    );

    @POST("donations-requests/{id}/notes")
    Call<NoteDto> createNote(
            @Header("Authorization") String authorization,
            @Path("id") String donationRequestId,
            @Body NoteRequest request
    );

    @PUT("donations-requests/{id}/notes/{noteId}")
    Call<NoteDto> updateNote(
            @Header("Authorization") String authorization,
            @Path("id") String donationRequestId,
            @Path("noteId") String noteId,
            @Body NoteRequest request
    );

    @DELETE("donations-requests/{id}/notes/{noteId}")
    Call<Void> deleteNote(
            @Header("Authorization") String authorization,
            @Path("id") String donationRequestId,
            @Path("noteId") String noteId
    );

    @Multipart
    @POST("donations-requests/import/preview")
    Call<CsvPreviewResponse> previewDonationRequestImport(
            @Header("Authorization") String authorization,
            @Part MultipartBody.Part file,
            @Part("mode") RequestBody mode
    );

    @Multipart
    @POST("donations-requests/import/apply")
    Call<CsvApplyResponse> applyDonationRequestImport(
            @Header("Authorization") String authorization,
            @Part MultipartBody.Part file,
            @Part("mode") RequestBody mode
    );

    @Streaming
    @GET("donations-requests/export")
    Call<ResponseBody> exportDonationRequests(
            @Header("Authorization") String authorization
    );

    @GET("blood-group")
    Call<List<BloodGroupDto>> getBloodGroups(
            @Header("Authorization") String authorization
    );

    @POST("blood-group")
    Call<BloodGroupDto> createBloodGroup(
            @Header("Authorization") String authorization,
            @Body BloodGroupRequest request
    );

    @PUT("blood-group/{id}")
    Call<BloodGroupDto> updateBloodGroup(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body BloodGroupRequest request
    );

    @GET("tags")
    Call<List<TagDto>> getTags(@Header("Authorization") String authorization);

    @GET("tags/{id}")
    Call<TagDto> getTag(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("tags")
    Call<TagDto> createTag(
            @Header("Authorization") String authorization,
            @Body TagRequest request
    );

    @PUT("tags/{id}")
    Call<TagDto> updateTag(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body TagRequest request
    );

    @DELETE("tags/{id}")
    Call<Void> deleteTag(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @GET("admin/users")
    Call<PageDto<UserDto>> getUsers(
            @Header("Authorization") String authorization,
            @Query("page") Integer page,
            @Query("size") Integer size
    );

    @POST("admin/users")
    Call<CreatedUserResponseDto> createUser(
            @Header("Authorization") String authorization,
            @Body CreateUserRequest request
    );

    @PUT("admin/users/{id}")
    Call<UserDto> updateUser(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body UpdateUserRequest request
    );

    @POST("admin/users/{id}/reset-password")
    Call<ResetPasswordResponseDto> resetUserPassword(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @GET("admin/audit")
    Call<PageDto<AuditDto>> getAuditLog(
            @Header("Authorization") String authorization,
            @Query("page") Integer page,
            @Query("size") Integer size,
            @Query("sort") String sort
    );

    @GET("donors")
    Call<List<DonorDto>> getDonors(
            @Header("Authorization") String authorization
    );

    @GET("donors/me")
    Call<DonorDto> getCurrentDonor(
            @Header("Authorization") String authorization
    );

    @POST("donors")
    Call<DonorEntityDto> createDonor(
            @Header("Authorization") String authorization,
            @Body DonorRequest request
    );

    @PUT("donors/{id}")
    Call<DonorEntityDto> updateDonor(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body DonorRequest request
    );

    @DELETE("donors/{id}")
    Call<Void> deactivateDonor(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @GET("blood-batches")
    Call<List<BloodBatchDto>> getBloodBatches(
            @Header("Authorization") String authorization
    );

    @POST("blood-batches")
    Call<BloodBatchDto> createBloodBatch(
            @Header("Authorization") String authorization,
            @Body BloodBatchRequest request
    );

    @PUT("blood-batches/{id}")
    Call<BloodBatchDto> updateBloodBatch(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body BloodBatchRequest request
    );

    @DELETE("blood-batches/{id}")
    Call<Void> deactivateBloodBatch(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @GET("examination-requests")
    Call<List<MedicalExaminationAppointmentRequestDto>> getMedicalExaminationRequests(
            @Header("Authorization") String authorization
    );

    @POST("examination-requests")
    Call<MedicalExaminationAppointmentRequestDto> createMedicalExaminationRequest(
            @Header("Authorization") String authorization,
            @Body MedicalExaminationAppointmentCreateRequest request
    );

    @POST("examination-requests/{id}/approve")
    Call<MedicalExaminationAppointmentRequestDto> approveMedicalExaminationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @POST("examination-requests/{id}/reject")
    Call<MedicalExaminationAppointmentRequestDto> rejectMedicalExaminationRequest(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );

    @GET("examinations")
    Call<List<MedicalExaminationDto>> getMedicalExaminations(
            @Header("Authorization") String authorization
    );

    @POST("examinations")
    Call<MedicalExaminationDto> createMedicalExamination(
            @Header("Authorization") String authorization,
            @Body MedicalExaminationRecordRequest request
    );

    @GET("donations")
    Call<List<DonationDto>> getDonations(
            @Header("Authorization") String authorization
    );

    @POST("donations")
    Call<DonationDto> createDonationRecord(
            @Header("Authorization") String authorization,
            @Body DonationRecordRequest request
    );

    @PUT("donations/{id}")
    Call<DonationDto> updateDonation(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body DonationUpdateRequest request
    );

    @DELETE("donations/{id}")
    Call<Void> deactivateDonation(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );
}
