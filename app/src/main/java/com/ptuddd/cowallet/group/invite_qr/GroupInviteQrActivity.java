package com.ptuddd.cowallet.group.invite_qr;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.databinding.ActivityGroupInviteQrBinding;
import com.ptuddd.cowallet.group.list.GroupRepository;

public class GroupInviteQrActivity extends AppCompatActivity {

    private ActivityGroupInviteQrBinding binding;
    private GroupRepository repository;
    private String inviteCode = "";
    private String groupName = "Tham gia nhóm";

    private final ActivityResultLauncher<ScanOptions> qrLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    String scanned = result.getContents().trim();
                    if (scanned.startsWith("COWALLET:")) {
                        scanned = scanned.replace("COWALLET:", "").trim();
                    }
                    binding.etJoinCode.setText(scanned);
                    joinByCode(scanned);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupInviteQrBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new GroupRepository(this);
        boolean joinOnly = getIntent().getBooleanExtra("join_only", false);
        String passedName = getIntent().getStringExtra("group_name");
        String passedCode = getIntent().getStringExtra("invite_code");

        if (!TextUtils.isEmpty(passedName)) groupName = passedName;
        if (!TextUtils.isEmpty(passedCode)) inviteCode = passedCode;

        binding.tvGroupName.setText(groupName);
        if (joinOnly || TextUtils.isEmpty(inviteCode)) {
            binding.ivQrCode.setVisibility(View.GONE);
            binding.tvInviteCode.setText("------");
            binding.btnCopyCode.setEnabled(false);
            binding.btnShareInvite.setVisibility(View.GONE);
        } else {
            binding.tvInviteCode.setText(inviteCode);
            renderQrCode("COWALLET:" + inviteCode);
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnCopyCode.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Invite Code", inviteCode));
            Toast.makeText(this, "Đã sao chép mã mời: " + inviteCode, Toast.LENGTH_SHORT).show();
        });

        binding.btnShareInvite.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT,
                    "Tham gia nhóm \"" + groupName + "\" trên CoWallet bằng mã mời: " + inviteCode);
            startActivity(Intent.createChooser(share, "Chia sẻ mã mời"));
        });

        binding.btnScanQr.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setPrompt("Quét mã QR nhóm CoWallet");
            options.setBeepEnabled(true);
            options.setOrientationLocked(true);
            qrLauncher.launch(options);
        });

        binding.btnJoinByCode.setOnClickListener(v -> {
            String code = binding.etJoinCode.getText() != null
                    ? binding.etJoinCode.getText().toString().trim() : "";
            joinByCode(code);
        });
    }

    private void renderQrCode(String content) {
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            Bitmap bitmap = encoder.encodeBitmap(content, BarcodeFormat.QR_CODE, 500, 500);
            binding.ivQrCode.setImageBitmap(bitmap);
        } catch (Exception ignored) {
        }
    }

    private void joinByCode(String code) {
        if (TextUtils.isEmpty(code)) {
            Toast.makeText(this, "Vui lòng nhập mã mời", Toast.LENGTH_SHORT).show();
            return;
        }
        repository.joinGroupByCode(code, new GroupRepository.RepoCallback<Group>() {
            @Override
            public void onSuccess(Group data) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(GroupInviteQrActivity.this,
                        "Đã tham gia nhóm: " + data.name, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(GroupInviteQrActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
