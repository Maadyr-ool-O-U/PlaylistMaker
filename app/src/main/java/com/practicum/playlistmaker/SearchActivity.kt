package com.practicum.playlistmaker

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.EditorInfo
import android.view.View
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SearchActivity : AppCompatActivity() {

    private var searchText: String = ""
    private var lastSearchQuery: String = ""
    private lateinit var searchEditText: EditText
    private lateinit var tracksRecyclerView: RecyclerView
    private lateinit var placeholderContainer: LinearLayout
    private lateinit var placeholderImage: ImageView
    private lateinit var placeholderText: TextView
    private lateinit var refreshButton: Button

    private val iTunesBaseUrl = "https://itunes.apple.com"

    private val retrofit = Retrofit.Builder()
        .baseUrl(iTunesBaseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val iTunesService = retrofit.create(ITunesApi::class.java)

    private val tracks = ArrayList<Track>()
    private val adapter = TrackAdapter(tracks)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.search_layout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val ivArrowBack = findViewById<ImageView>(R.id.iv_arrow_back)
        searchEditText = findViewById(R.id.searchEditText)
        val clearIcon = findViewById<ImageView>(R.id.clearIcon)
        tracksRecyclerView = findViewById(R.id.Tracks)
        placeholderContainer = findViewById(R.id.placeholderContainer)
        placeholderImage = findViewById(R.id.placeholderImage)
        placeholderText = findViewById(R.id.placeholderText)
        refreshButton = findViewById(R.id.refreshButton)
        tracksRecyclerView.adapter = adapter

        ivArrowBack.setOnClickListener {
            finish()
        }

        clearIcon.setOnClickListener {
            searchEditText.setText("")
            searchEditText.clearFocus()
            val inputMethodManager =
                getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            inputMethodManager?.hideSoftInputFromWindow(searchEditText.windowToken, 0)

            tracks.clear()
            adapter.notifyDataSetChanged()
            hidePlaceholder()
        }

        refreshButton.setOnClickListener {
            if (lastSearchQuery.isNotEmpty()) {
                searchTracks(lastSearchQuery)
            }
        }

        searchEditText.doOnTextChanged { s, _, _, _ ->
            searchText = s?.toString() ?: ""
            clearIcon.visibility = if (s.isNullOrEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }
        }

        searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                if (searchEditText.text.isNotEmpty()) {
                    searchTracks(searchEditText.text.toString())
                }
                true
            } else {
                false
            }
        }
    }

    private fun searchTracks(query: String) {
        lastSearchQuery = query
        iTunesService.search(query).enqueue(object : Callback<TracksResponse> {
            override fun onResponse(
                call: Call<TracksResponse>,
                response: Response<TracksResponse>
            ) {
                if (response.isSuccessful) {
                    tracks.clear()
                    val results = response.body()?.results
                    if (!results.isNullOrEmpty()) {
                        tracks.addAll(results)
                        adapter.notifyDataSetChanged()
                        hidePlaceholder()
                    } else {
                        adapter.notifyDataSetChanged()
                        showEmptyPlaceholder()
                    }
                } else {
                    tracks.clear()
                    adapter.notifyDataSetChanged()
                    showErrorPlaceholder()
                }
            }
            override fun onFailure(call: Call<TracksResponse>, t: Throwable) {
                tracks.clear()
                adapter.notifyDataSetChanged()
                showErrorPlaceholder()
            }
        })
    }

    private fun showEmptyPlaceholder() {
        tracksRecyclerView.visibility = View.GONE
        placeholderContainer.visibility = View.VISIBLE
        placeholderImage.setImageResource(R.drawable.ic_nothing_found)
        placeholderText.text = getString(R.string.nothing_was_found)
        refreshButton.visibility = View.GONE
    }

    private fun showErrorPlaceholder() {
        tracksRecyclerView.visibility = View.GONE
        placeholderContainer.visibility = View.VISIBLE
        placeholderImage.setImageResource(R.drawable.ic_no_inet)
        placeholderText.text = getString(R.string.connection_problem)
        refreshButton.visibility = View.VISIBLE
    }

    private fun hidePlaceholder() {
        placeholderContainer.visibility = View.GONE
        tracksRecyclerView.visibility = View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SEARCH_TEXT_KEY, searchText)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        searchText = savedInstanceState.getString(SEARCH_TEXT_KEY, "")
        searchEditText.setText(searchText)
    }

    companion object {
        private const val SEARCH_TEXT_KEY = "SEARCH_TEXT"
    }
}