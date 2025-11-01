package com.example.udbstudentapp.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.User
import com.example.udbstudentapp.databinding.FragmentRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterFragment : Fragment(R.layout.fragment_register) {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db   by lazy { FirebaseDatabase.getInstance().getReference("users") }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentRegisterBinding.bind(view)

        binding.btnCreateAccount.setOnClickListener { createAccount() }
        binding.tvGoLogin.setOnClickListener {
            findNavController().navigate(R.id.action_register_to_login)
        }
    }

    private fun createAccount() {
        val nombre = binding.etNombre.text?.toString()?.trim().orEmpty()
        val email  = binding.etEmailReg.text?.toString()?.trim().orEmpty()
        val pass   = binding.etPassReg.text?.toString()?.trim().orEmpty()
        val uni    = binding.etUniversidad.text?.toString()?.trim().orEmpty()
        val carr   = binding.etCarrera.text?.toString()?.trim().orEmpty()
        val sem    = binding.etSemestre.text?.toString()?.trim().orEmpty()

        // Validaciones simples
        var ok = true
        if (nombre.isEmpty()) { binding.tilNombre.error = "Requerido"; ok = false } else binding.tilNombre.error = null
        if (email.isEmpty())  { binding.tilEmailReg.error = "Requerido"; ok = false } else binding.tilEmailReg.error = null
        if (pass.length < 6)  { binding.tilPassReg.error = "Mínimo 6 caracteres"; ok = false } else binding.tilPassReg.error = null
        if (!ok) return

        setLoading(true)

        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                setLoading(false)
                Toast.makeText(requireContext(),
                    task.exception?.localizedMessage ?: "Error creando usuario",
                    Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }

            val uid = auth.currentUser?.uid ?: run {
                setLoading(false)
                Toast.makeText(requireContext(), "UID no disponible", Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }

            val user = User(
                uid = uid,
                nombre = nombre,
                email = email,
                universidad = uni,
                carrera = carr,
                semestre = sem,
                fotoUrl = null
            )

            db.child(uid).setValue(user).addOnCompleteListener { writeTask ->
                setLoading(false)
                if (writeTask.isSuccessful) {
                    // Ir a Home y limpiar backstack (configurado en nav_graph)
                    findNavController().navigate(R.id.action_register_to_home)
                } else {
                    Toast.makeText(requireContext(),
                        writeTask.exception?.localizedMessage ?: "Error guardando perfil",
                        Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressReg.isVisible = loading
        binding.btnCreateAccount.isEnabled = !loading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
