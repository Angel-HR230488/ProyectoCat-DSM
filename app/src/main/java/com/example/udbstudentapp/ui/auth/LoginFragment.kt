package com.example.udbstudentapp.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.udbstudentapp.R
import com.example.udbstudentapp.databinding.FragmentLoginBinding
import com.google.firebase.auth.FirebaseAuth

class LoginFragment : Fragment(R.layout.fragment_login) {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentLoginBinding.bind(view)

        // Si ya hay sesión ir directo a Home
        auth.currentUser?.let {
            goHome()
            return
        }

        binding.btnLogin.setOnClickListener { doLogin() }
        binding.tvGoRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }
        binding.tvForgot.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
            if (email.isEmpty()) {
                Toast.makeText(requireContext(), "Ingresa tu correo para enviar enlace", Toast.LENGTH_LONG).show()
            } else {
                binding.progress.isVisible = true
                auth.sendPasswordResetEmail(email).addOnCompleteListener { task ->
                    binding.progress.isVisible = false
                    if (task.isSuccessful) {
                        Toast.makeText(requireContext(), "Revisa tu correo para restablecer la contraseña", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(requireContext(), task.exception?.localizedMessage ?: "Error enviando correo", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun doLogin() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val pass  = binding.etPass.text?.toString()?.trim().orEmpty()

        if (email.isEmpty()) {
            binding.tilEmail.error = "Ingrese su correo"
            return
        } else binding.tilEmail.error = null

        if (pass.isEmpty()) {
            binding.tilPass.error = "Ingrese su contraseña"
            return
        } else binding.tilPass.error = null

        binding.progress.isVisible = true
        binding.btnLogin.isEnabled = false

        auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
            binding.progress.isVisible = false
            binding.btnLogin.isEnabled = true
            if (task.isSuccessful) {
                goHome()
            } else {
                Toast.makeText(requireContext(),
                    task.exception?.localizedMessage ?: "Error iniciando sesión",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun goHome() {
        findNavController().navigate(R.id.action_login_to_home)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
