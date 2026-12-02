package com.example.pukul_tikus.ui.howto

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.databinding.FragmentHowToPlayBinding
import com.example.pukul_tikus.databinding.ItemHowtoBinding
import com.example.pukul_tikus.ui.PixelUi

class HowToPlayFragment : Fragment() {

    private var _binding: FragmentHowToPlayBinding? = null
    private val binding get() = _binding!!

    private data class HowToItem(val iconRes: Int, val title: String, val body: String)

    private val items = listOf(
        HowToItem(
            R.drawable.hole_empty, "TUJUAN",
            "Pukul tikus yang muncul dari lubang sebelum menghilang. Capai target skor sebelum waktu habis."
        ),
        HowToItem(
            R.drawable.hole_mole, "TIKUS BIASA",
            "Pukul untuk mendapat 10 poin."
        ),
        HowToItem(
            R.drawable.hole_golden, "TIKUS EMAS",
            "Bernilai 50 poin! Jarang muncul, jadi jangan sampai terlewat."
        ),
        HowToItem(
            R.drawable.hole_bomb, "BOM",
            "Jangan dipukul! Setiap bom yang kena mengurangi 1 nyawa."
        ),
        HowToItem(
            R.drawable.heart_full, "NYAWA & BINTANG",
            "Kamu punya 3 nyawa. Bintang yang didapat sama dengan sisa nyawa saat level selesai."
        ),
        HowToItem(
            R.drawable.star_full, "MODE ENDLESS",
            "Tanpa waktu dan target. Main sampai nyawa habis, tikus makin cepat seiring skor naik. Rekor tertinggi tersimpan."
        )
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHowToPlayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        for (item in items) {
            val row = ItemHowtoBinding.inflate(layoutInflater, binding.llItems, false)
            row.ivIcon.setImageDrawable(PixelUi.drawable(requireContext(), item.iconRes))
            row.tvTitle.text = item.title
            row.tvBody.text = item.body
            binding.llItems.addView(row.root)
        }

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}