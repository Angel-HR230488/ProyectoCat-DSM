package com.example.udbstudentapp.ui.perfil

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.udbstudentapp.R
import com.example.udbstudentapp.databinding.DialogEditProfileBinding
import com.example.udbstudentapp.databinding.FragmentPerfilBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class PerfilFragment : Fragment() {

    private var _binding: FragmentPerfilBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPerfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Cargar datos del usuario
        val user = auth.currentUser
        binding.tvName.text = user?.displayName ?: getString(R.string.profile_name_placeholder)
        binding.tvEmail.text = user?.email ?: getString(R.string.profile_email_placeholder)

        // Editar nombre
        binding.btnEditName.setOnClickListener { showEditNameDialog() }

        // Cambiar contraseña (envía correo)
        binding.btnChangePassword.setOnClickListener {
            val email = user?.email
            if (email.isNullOrBlank()) {
                Toast.makeText(requireContext(), R.string.profile_no_email, Toast.LENGTH_SHORT).show()
            } else {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), R.string.profile_reset_sent, Toast.LENGTH_LONG).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), it.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                    }
            }
        }

        // Cerrar sesión
        binding.btnSignOut.setOnClickListener {
            auth.signOut()
            Toast.makeText(requireContext(), R.string.profile_signed_out, Toast.LENGTH_SHORT).show()

        }

        // Modo oscuro / claro
        val prefs = requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val dark = prefs.getBoolean("dark_mode", false)
        binding.switchDarkMode.isChecked = dark
        applyNightMode(dark)

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            applyNightMode(isChecked)
        }
    }

    private fun applyNightMode(enable: Boolean) {
        AppCompatDelegate.setDefaultNightMode(
            if (enable) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun showEditNameDialog() {
        val dialogBinding = DialogEditProfileBinding.inflate(layoutInflater)
        dialogBinding.etNewName.setText(binding.tvName.text)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnSave.setOnClickListener {
            val newName = dialogBinding.etNewName.text?.toString()?.trim().orEmpty()
            if (newName.isEmpty()) {
                Toast.makeText(requireContext(), R.string.profile_name_empty, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = auth.currentUser ?: return@setOnClickListener
            val updates = UserProfileChangeRequest.Builder()
                .setDisplayName(newName)
                .build()

            user.updateProfile(updates)
                .addOnSuccessListener {
                    binding.tvName.text = newName
                    Toast.makeText(requireContext(), R.string.profile_name_updated, Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
                .addOnFailureListener {
                    Toast.makeText(requireContext(), it.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                }
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
