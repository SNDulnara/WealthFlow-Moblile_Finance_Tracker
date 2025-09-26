package com.example.wealthflow

import android.Manifest

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream

class UserProfileActivity : AppCompatActivity() {

    private lateinit var profileImageView: ImageView
    private val IMAGE_FILE_NAME = "user_profile_image.png"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_profile)

        createNotificationChannel()

        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val username = sharedPreferences.getString("username", "Unknown")
        val email = sharedPreferences.getString("email", "Unknown")

        val usernameTextView = findViewById<TextView>(R.id.usernameTextView)
        val emailTextView = findViewById<TextView>(R.id.emailTextView)
        val changePasswordEditText = findViewById<EditText>(R.id.changePasswordEditText)
        val changePasswordButton = findViewById<Button>(R.id.changePasswordButton)
        val logoutButton = findViewById<Button>(R.id.logoutButton)

        profileImageView = findViewById(R.id.profileImageView)
        val changePicButton = findViewById<Button>(R.id.changePicButton)
        val deletePicButton = findViewById<Button>(R.id.deletePicButton)

        usernameTextView.text = "Username: $username"
        emailTextView.text = "Email: $email"

        loadProfileImage()

        changePicButton.setOnClickListener {
            requestImagePermission()
        }

        deletePicButton.setOnClickListener {
            deleteFile(IMAGE_FILE_NAME)
            profileImageView.setImageResource(R.drawable.userr)
            Toast.makeText(this, "Profile picture deleted", Toast.LENGTH_SHORT).show()
        }

        changePasswordButton.setOnClickListener {
            val newPassword = changePasswordEditText.text.toString()
            if (!newPassword.matches(Regex("\\d{8}"))) {
                Toast.makeText(this, "Password must be exactly 8 digits", Toast.LENGTH_SHORT).show()
            } else {
                sharedPreferences.edit().putString("password", newPassword).apply()
                showNotification("Password Changed", "Your password was successfully updated.", 1001)
                Toast.makeText(this, "Password updated. Please log in again.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }

        logoutButton.setOnClickListener {
            sharedPreferences.edit().clear().apply()
            deleteFile(IMAGE_FILE_NAME)
            showNotification("Logged Out", "You have successfully logged out.", 1002)
            Toast.makeText(this, "Logged out!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, SignUpActivity::class.java))
            finish()
        }
    }


    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "user_actions_channel",
                "User Actions",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for user profile actions"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(title: String, message: String, notificationId: Int) {
        val builder = NotificationCompat.Builder(this, "user_actions_channel")
            .setSmallIcon(R.drawable.applogo)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
    }


    private fun loadProfileImage() {
        val file = File(filesDir, IMAGE_FILE_NAME)
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            profileImageView.setImageBitmap(bitmap)
        } else {
            profileImageView.setImageResource(R.drawable.applogo)
        }
    }

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val inputStream = contentResolver.openInputStream(it)
            val file = File(filesDir, IMAGE_FILE_NAME)
            FileOutputStream(file).use { output ->
                inputStream?.copyTo(output)
            }
            loadProfileImage()
            Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show()
        }
    }


    private fun requestImagePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_MEDIA_IMAGES), 10)
            } else {
                imagePickerLauncher.launch("image/*")
            }
        } else {
            imagePickerLauncher.launch("image/*")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            imagePickerLauncher.launch("image/*")
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }
}
