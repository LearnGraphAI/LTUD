package com.example.ltud.feature.scanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.provider.DocumentsContract;
import android.text.format.Formatter;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.GraphRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.feature.auth.AuthErrorText;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SlideScannerActivity extends AppCompatActivity {
    public static final String EXTRA_SUBJECT_ID = "subject_id";
    public static final String EXTRA_SUBJECT_NAME = "subject_name";
    private static final String STATE_URI = "selected_uri";
    private static final String STATE_SUBJECT_ID = "selected_subject_id";
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private GraphRepository graphs;
    private long subjectId;
    private String subjectName;
    private Uri selectedUri;
    private boolean busy;
    private View rootScanner;
    private View bottomCtaBar;
    private MaterialButton btnAnalyzeAi;
    private Snackbar progressMessage;
    private View emptyState;
    private View pdfPreview;
    private View statusCard;
    private ImageView preview;
    private TextView status;
    private TextView subjectLabel;
    private TextView fileName;
    private TextView fileMeta;
    private ScanUpload.FileInfo selectedFile;

    private final ActivityResultLauncher<String> picker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) selectFile(uri);
            });
    private final ActivityResultLauncher<Intent> pdfPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() != RESULT_OK || data == null || data.getData() == null) return;
                Uri uri = data.getData();
                if ((data.getFlags() & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // The temporary read grant remains valid for this upload.
                    }
                }
                selectFile(uri);
            });
    private final ActivityResultLauncher<Intent> review = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) finish();
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_slide_scanner);
        graphs = new GraphRepository(this);
        rootScanner = findViewById(R.id.rootScanner);
        bottomCtaBar = findViewById(R.id.bottomCtaBar);
        btnAnalyzeAi = findViewById(R.id.btnAnalyzeAi);
        emptyState = findViewById(R.id.scannerEmptyState);
        pdfPreview = findViewById(R.id.scannerPdfPreview);
        statusCard = findViewById(R.id.scannerStatusCard);
        preview = findViewById(R.id.ivSlidePreview);
        status = findViewById(R.id.tvWarningBody);
        subjectLabel = findViewById(R.id.tvBannerPageSubject);
        fileName = findViewById(R.id.scannerFileName);
        fileMeta = findViewById(R.id.scannerFileMeta);
        AppHeaderView header = findViewById(R.id.headerScanner);
        header.applyTopBarInsets();
        SystemBarInsets.applyBottomBarPadding(bottomCtaBar);
        ProfileAvatarStorage.bindHeaderOnResume(this, header);
        BottomNavHelper.bindSecondaryProfileAvatar(this, header);
        header.setOnBackClickListener(v -> finish());
        subjectId = state != null ? state.getLong(STATE_SUBJECT_ID, -1)
                : getIntent().getLongExtra(EXTRA_SUBJECT_ID, -1);
        subjectName = getIntent().getStringExtra(EXTRA_SUBJECT_NAME);
        if (state != null) {
            Uri restored = state.getParcelable(STATE_URI);
            if (restored != null) selectFile(restored);
        }
        if (subjectName != null) subjectLabel.setText(subjectName);
        findViewById(R.id.btnPickImage).setOnClickListener(v -> chooseFile());
        findViewById(R.id.chipUploadSlide).setOnClickListener(v -> chooseFile());
        btnAnalyzeAi.setOnClickListener(v -> analyze());
        if (subjectId <= 0) chooseSubject();
    }

    private void chooseSubject() {
        new SubjectRepository(this).listSubjects(1, 100, null, "name_asc", result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess() || result.value == null) {
                statusCard.setVisibility(View.VISIBLE);
                status.setText(AuthErrorText.forResult(result));
                return;
            }
            List<SubjectDto> subjects = result.value.subjects;
            if (subjects.isEmpty()) {
                showStatus(R.string.scanner_subject_required);
                return;
            }
            String[] names = new String[subjects.size()];
            for (int i = 0; i < subjects.size(); i++) names[i] = subjects.get(i).name;
            new MaterialAlertDialogBuilder(this).setTitle(R.string.scanner_choose_subject)
                    .setItems(names, (dialog, which) -> {
                        subjectId = subjects.get(which).id;
                        subjectName = subjects.get(which).name;
                        subjectLabel.setText(subjectName);
                        updateAnalyzeButton();
                    }).show();
        });
    }

    private void chooseFile() {
        if (busy) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.scanner_choose_file)
                .setItems(new String[]{getString(R.string.scanner_choose_image),
                        getString(R.string.scanner_choose_pdf)},
                        (d, which) -> {
                            if (which == 0) picker.launch("image/*");
                            else openPdfPicker();
                        })
                .show();
    }

    private void openPdfPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri downloads = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", "primary:Download");
            intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, downloads);
        }
        pdfPicker.launch(intent);
    }

    private void selectFile(Uri uri) {
        btnAnalyzeAi.setText(R.string.scanner_cta_analyze_ai);
        selectedUri = uri;
        selectedFile = null;
        updateAnalyzeButton();
        showStatus(R.string.scanner_validating);
        io.execute(() -> {
            try {
                ScanUpload.FileInfo info = ScanUpload.inspect(getContentResolver(), uri);
                runOnUiThread(() -> {
                    if (!alive() || !uri.equals(selectedUri)) return;
                    selectedFile = info;
                    updatePreview(uri, info);
                    statusCard.setVisibility(View.GONE);
                    updateAnalyzeButton();
                });
            } catch (IOException | SecurityException error) {
                runOnUiThread(() -> {
                    if (!alive() || !uri.equals(selectedUri)) return;
                    selectedUri = null;
                    selectedFile = null;
                    updateAnalyzeButton();
                    fail(error.getMessage());
                });
            }
        });
    }

    private void updatePreview(Uri uri, ScanUpload.FileInfo info) {
        emptyState.setVisibility(View.GONE);
        if (info.pdf) {
            preview.setVisibility(View.GONE);
            pdfPreview.setVisibility(View.VISIBLE);
        } else {
            pdfPreview.setVisibility(View.GONE);
            preview.setVisibility(View.VISIBLE);
            preview.setImageURI(uri);
        }
        fileName.setText(info.name);
        fileName.setVisibility(View.VISIBLE);
        fileMeta.setText(getString(R.string.scanner_file_meta,
                info.pdf ? getString(R.string.scanner_pdf_document) : getString(R.string.scanner_image_document),
                Formatter.formatFileSize(this, info.size)));
        fileMeta.setVisibility(View.VISIBLE);
        ((MaterialButton) findViewById(R.id.chipUploadSlide)).setText(R.string.scanner_change_document);
    }

    private void updateAnalyzeButton() {
        btnAnalyzeAi.setEnabled(!busy && subjectId > 0 && selectedFile != null);
    }

    private void analyze() {
        if (busy) return;
        if (subjectId <= 0) { chooseSubject(); return; }
        if (selectedUri == null || selectedFile == null) { showStatus(R.string.scanner_select_first); return; }
        busy = true;
        // FAILED scans are terminal. A retry starts a new upload with the selected URI.
        btnAnalyzeAi.setText(R.string.scanner_cta_analyze_ai);
        updateAnalyzeButton();
        showStatus(R.string.scanner_validating);
        Uri uri = selectedUri;
        io.execute(() -> {
            try {
                ScanUpload.FileInfo file = ScanUpload.inspect(getContentResolver(), uri);
                JSONObject request = new JSONObject().put("document_title", file.name)
                        .put("filename", file.name).put("mime_type", file.mime)
                        .put("file_size_bytes", file.size);
                runOnUiThread(() -> {
                    if (!alive() || !uri.equals(selectedUri)) return;
                    presignAndUpload(uri, file, request);
                });
            } catch (IOException | JSONException | SecurityException error) {
                runOnUiThread(() -> fail(error.getMessage()));
            }
        });
    }

    private void presignAndUpload(Uri uri, ScanUpload.FileInfo file, JSONObject request) {
        showStatus(R.string.scanner_presigning);
        graphs.presign(subjectId, request, result -> {
            if (!alive()) return;
            if (!result.isSuccess() || result.value == null) {
                failApi(result, true); return;
            }
            JSONObject presign = result.value;
            long scanId = presign.optLong("scan_id", -1);
            if (scanId <= 0) { fail("INVALID_UPLOAD_RESPONSE"); return; }
            showStatus(R.string.scanner_uploading);
            io.execute(() -> {
                try {
                    ScanUpload.put(getContentResolver(), uri, presign, file.size);
                    runOnUiThread(() -> {
                        if (!alive() || !uri.equals(selectedUri)) return;
                        extract(scanId, file.pdf);
                    });
                } catch (IOException | SecurityException error) {
                    runOnUiThread(() -> fail(error.getMessage()));
                }
            });
        });
    }

    private void extract(long scanId, boolean pdf) {
        if (!alive()) return;
        showStatus(R.string.scanner_extracting);
        graphs.extract(subjectId, scanId, pdf, result -> {
            if (!alive()) return;
            if (!result.isSuccess() || result.value == null) {
                failApi(result, false); return;
            }
            showStatus(R.string.scanner_reviewing);
            JSONObject extracted = result.value;
            if (extracted.optLong("scan_id", -1) != scanId) {
                fail("INVALID_EXTRACTION_RESPONSE");
                return;
            }
            busy = false;
            updateAnalyzeButton();
            Intent intent = new Intent(this, ExtractionReviewActivity.class);
            intent.putExtra(EXTRA_SUBJECT_ID, subjectId);
            intent.putExtra(EXTRA_SUBJECT_NAME, subjectName);
            intent.putExtra(ExtractionReviewActivity.EXTRA_SCAN_ID, scanId);
            review.launch(intent);
        });
    }

    private boolean alive() { return !isFinishing() && !isDestroyed(); }
    private void failApi(AuthRepository.Result<?> result, boolean presigning) {
        int message;
        if ("DATABASE_UNAVAILABLE".equals(result.code)) {
            message = R.string.scanner_database_unavailable;
        } else if ("SERVICE_UNAVAILABLE".equals(result.code)) {
            message = presigning ? R.string.scanner_storage_unavailable
                    : R.string.scanner_ai_unavailable;
        } else if ("OCR_UNAVAILABLE".equals(result.code)) {
            message = R.string.scanner_ocr_unavailable;
        } else if ("AI_SERVICE_TIMEOUT".equals(result.code)) {
            message = R.string.scanner_ai_timeout;
        } else if ("AI_SERVICE_ERROR".equals(result.code)) {
            message = R.string.scanner_ai_unavailable;
        } else if ("FILE_NOT_UPLOADED".equals(result.code)) {
            message = R.string.scanner_file_not_uploaded;
        } else if ("PREVIEW_LIMIT_REACHED".equals(result.code)) {
            message = R.string.scanner_preview_limit;
        } else if ("SCAN_FAILED".equals(result.code)) {
            message = R.string.scanner_scan_failed;
        } else if ("SCAN_EXPIRED".equals(result.code)) {
            message = R.string.scanner_scan_expired;
        } else if ("SCAN_STATE_CHANGED".equals(result.code)) {
            message = R.string.scanner_scan_state_changed;
        } else if ("NO_CONCEPTS".equals(result.code)) {
            message = R.string.scanner_no_concepts;
        } else if ("UNREADABLE_DOCUMENT".equals(result.code)) {
            message = R.string.scanner_unreadable_document;
        } else {
            message = AuthErrorText.forResult(result);
        }
        fail(getString(message));
    }
    private void fail(String message) {
        if (!alive()) return;
        if (progressMessage != null) progressMessage.dismiss();
        if (busy && selectedFile != null) btnAnalyzeAi.setText(R.string.scanner_retry);
        busy = false;
        updateAnalyzeButton();
        int known = 0;
        if ("UNSUPPORTED_FILE_TYPE".equals(message)) known = R.string.scanner_type_error;
        else if ("FILE_TOO_LARGE".equals(message)) known = R.string.scanner_size_error;
        else if ("EMPTY_FILE".equals(message)) known = R.string.scanner_empty_error;
        else if ("UPLOAD_URL_EXPIRED".equals(message)) known = R.string.scanner_expired_error;
        else if ("UPLOAD_FAILED".equals(message)) known = R.string.scanner_upload_error;
        statusCard.setVisibility(View.VISIBLE);
        status.setText(known != 0 ? getString(known) : getString(R.string.scanner_error_format,
                message == null ? getString(R.string.scanner_unknown_error) : message));
        status.post(() -> {
            if (alive() && !busy && status.isShown()) {
                status.requestRectangleOnScreen(new android.graphics.Rect(0, 0, status.getWidth(), status.getHeight()));
            }
        });
    }
    private void showStatus(int text) {
        statusCard.setVisibility(View.VISIBLE);
        status.setText(text);
        if (progressMessage != null) progressMessage.dismiss();
        progressMessage = Snackbar.make(rootScanner, text, Snackbar.LENGTH_SHORT).setAnchorView(bottomCtaBar);
        progressMessage.show();
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong(STATE_SUBJECT_ID, subjectId);
        if (selectedUri != null) state.putParcelable(STATE_URI, selectedUri);
    }
    @Override protected void onDestroy() { super.onDestroy(); io.shutdownNow(); }
}
