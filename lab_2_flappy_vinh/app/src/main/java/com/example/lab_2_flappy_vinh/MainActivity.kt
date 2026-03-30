package com.example.lab_2_flappy_vinh

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.Switch
import android.widget.TextView
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    private lateinit var gameView: GameView
    private lateinit var scoreText: TextView
    private lateinit var menuOverlay: View
    private lateinit var gameOverOverlay: View
    private lateinit var pauseOverlay: View
    private lateinit var finalScoreText: TextView
    private lateinit var startButton: Button
    private lateinit var restartButton: Button
    private lateinit var resumeButton: Button
    private lateinit var quitToMenuButton: Button
    private lateinit var settingsButton: ImageButton
    private lateinit var modeSwitch: Switch
    private lateinit var modeLabelText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        scoreText = findViewById(R.id.scoreText)
        menuOverlay = findViewById(R.id.menuOverlay)
        gameOverOverlay = findViewById(R.id.gameOverOverlay)
        pauseOverlay = findViewById(R.id.pauseOverlay)
        finalScoreText = findViewById(R.id.finalScoreText)
        startButton = findViewById(R.id.startButton)
        restartButton = findViewById(R.id.restartButton)
        resumeButton = findViewById(R.id.resumeButton)
        quitToMenuButton = findViewById(R.id.quitToMenuButton)
        settingsButton = findViewById(R.id.settingsButton)
        modeSwitch = findViewById(R.id.modeSwitch)
        modeLabelText = findViewById(R.id.modeLabelText)

        // Keep mode controls clickable even when menu overlay is visible.
        modeLabelText.bringToFront()
        modeSwitch.bringToFront()

        gameView.gameListener = object : GameView.GameListener {
            override fun onScoreChanged(score: Int) {
                scoreText.text = score.toString()
            }

            override fun onStateChanged(state: GameView.GameState, score: Int) {
                updateOverlayState(state, score)
            }
        }

        startButton.setOnClickListener { gameView.startGameByTap() }
        restartButton.setOnClickListener { gameView.startGameByTap() }
        menuOverlay.setOnClickListener { gameView.startGameByTap() }

        settingsButton.setOnClickListener {
            gameView.pauseForSettings()
        }

        resumeButton.setOnClickListener {
            gameView.resumeFromSettings()
        }

        quitToMenuButton.setOnClickListener {
            gameView.quitToMenu()
        }

        modeSwitch.setOnCheckedChangeListener { _, isChecked ->
            gameView.setAiMode(isChecked)
            updateModeLabel(isChecked)
        }

        updateModeLabel(modeSwitch.isChecked)
        updateOverlayState(GameView.GameState.MENU, 0)
    }

    override fun onResume() {
        super.onResume()
        gameView.resumeGameLoop()
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGameLoop()
    }

    private fun updateOverlayState(state: GameView.GameState, score: Int) {
        when (state) {
            GameView.GameState.MENU -> {
                menuOverlay.visibility = View.VISIBLE
                gameOverOverlay.visibility = View.GONE
                pauseOverlay.visibility = View.GONE
                scoreText.visibility = View.GONE
                settingsButton.visibility = View.GONE
                modeSwitch.visibility = View.VISIBLE
                modeLabelText.visibility = View.VISIBLE
                scoreText.text = getString(R.string.score_zero)
                finalScoreText.text = getString(R.string.final_score_default)
                updateModeLabel(modeSwitch.isChecked)
                modeLabelText.bringToFront()
                modeSwitch.bringToFront()
            }

            GameView.GameState.READY -> {
                menuOverlay.visibility = View.GONE
                gameOverOverlay.visibility = View.GONE
                pauseOverlay.visibility = View.GONE
                scoreText.visibility = View.VISIBLE
                settingsButton.visibility = View.VISIBLE
                modeSwitch.visibility = View.VISIBLE
                modeLabelText.visibility = View.VISIBLE
                scoreText.text = score.toString()
                updateModeLabel(modeSwitch.isChecked)
            }

            GameView.GameState.PLAYING -> {
                menuOverlay.visibility = View.GONE
                gameOverOverlay.visibility = View.GONE
                pauseOverlay.visibility = View.GONE
                scoreText.visibility = View.VISIBLE
                settingsButton.visibility = View.VISIBLE
                modeSwitch.visibility = View.VISIBLE
                modeLabelText.visibility = View.VISIBLE
                scoreText.text = score.toString()
                updateModeLabel(modeSwitch.isChecked)
            }

            GameView.GameState.PAUSED -> {
                menuOverlay.visibility = View.GONE
                gameOverOverlay.visibility = View.GONE
                pauseOverlay.visibility = View.VISIBLE
                scoreText.visibility = View.VISIBLE
                settingsButton.visibility = View.VISIBLE
                modeSwitch.visibility = View.VISIBLE
                modeLabelText.visibility = View.VISIBLE
                scoreText.text = score.toString()
                updateModeLabel(modeSwitch.isChecked)
            }

            GameView.GameState.GAME_OVER -> {
                menuOverlay.visibility = View.GONE
                gameOverOverlay.visibility = View.VISIBLE
                pauseOverlay.visibility = View.GONE
                scoreText.visibility = View.VISIBLE
                settingsButton.visibility = View.GONE
                modeSwitch.visibility = View.VISIBLE
                modeLabelText.visibility = View.VISIBLE
                scoreText.text = score.toString()
                finalScoreText.text = getString(R.string.final_score_format, score)
                updateModeLabel(modeSwitch.isChecked)
            }
        }
    }

    private fun updateModeLabel(isAiMode: Boolean) {
        modeLabelText.text = if (isAiMode) {
            getString(R.string.mode_label_ai)
        } else {
            getString(R.string.mode_label_manual)
        }
    }
}