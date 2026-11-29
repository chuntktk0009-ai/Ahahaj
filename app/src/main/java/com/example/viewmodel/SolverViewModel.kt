package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cube.CubeColor
import com.example.cube.CubeState
import com.example.cube.CubeValidator
import com.example.cube.Face
import com.example.cube.KociembaSolver
import com.example.cube.Move
import com.example.cube.SolveResult
import com.example.cube.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SolverUiState(
    val inputState: CubeState = CubeState.emptyWithFixedCenters(),
    val selectedFace: Face = Face.F,
    val selectedBrushColor: CubeColor = CubeColor.GREEN,
    val undoStack: List<CubeState> = emptyList(),
    val validationResult: ValidationResult? = null,
    val isSolving: Boolean = false,
    val solveError: String? = null,
    val initialCubeForGuide: CubeState? = null,
    val solveResult: SolveResult? = null,
    val scannedFacesDone: Set<Face> = emptySet()
)

class SolverViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SolverUiState())
    val uiState: StateFlow<SolverUiState> = _uiState.asStateFlow()

    fun selectFace(face: Face) {
        _uiState.update { it.copy(selectedFace = face) }
    }

    fun selectBrushColor(color: CubeColor) {
        _uiState.update { it.copy(selectedBrushColor = color) }
    }

    fun paintFacelet(localIndex: Int) {
        if (localIndex == 4) return // Ô trung tâm cố định
        _uiState.update { current ->
            val globalIdx = current.selectedFace.offset + localIndex
            val nextState = current.inputState.withFacelet(globalIdx, current.selectedBrushColor)
            if (nextState == current.inputState) return@update current
            current.copy(
                inputState = nextState,
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                validationResult = null,
                solveError = null
            )
        }
    }

    fun undo() {
        _uiState.update { current ->
            val prev = current.undoStack.lastOrNull() ?: return@update current
            current.copy(
                inputState = prev,
                undoStack = current.undoStack.dropLast(1),
                validationResult = null,
                solveError = null
            )
        }
    }

    fun clearCurrentFace() {
        _uiState.update { current ->
            val cleared = List<CubeColor?>(9) { idx ->
                if (idx == 4) current.selectedFace.centerColor else null
            }
            val nextState = current.inputState.withFaceColors(current.selectedFace, cleared)
            current.copy(
                inputState = nextState,
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                validationResult = null,
                solveError = null
            )
        }
    }

    fun resetAllFaces() {
        _uiState.update { current ->
            current.copy(
                inputState = CubeState.emptyWithFixedCenters(),
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                validationResult = null,
                solveError = null,
                scannedFacesDone = emptySet()
            )
        }
    }

    fun loadSolvedPreset() {
        _uiState.update { current ->
            current.copy(
                inputState = CubeState.solved(),
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                validationResult = ValidationResult.Valid,
                solveError = null
            )
        }
    }

    fun loadRandomScramble(length: Int = 18) {
        val (_, scrambled) = CubeState.generateScramble(length)
        _uiState.update { current ->
            current.copy(
                inputState = scrambled,
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                validationResult = null,
                solveError = null
            )
        }
    }

    fun applyScannedFace(face: Face, colors9: List<CubeColor>) {
        _uiState.update { current ->
            val nextState = current.inputState.withFaceColors(face, colors9)
            current.copy(
                inputState = nextState,
                undoStack = (current.undoStack + current.inputState).takeLast(40),
                scannedFacesDone = current.scannedFacesDone + face,
                validationResult = null,
                solveError = null
            )
        }
    }

    fun validateInput(): ValidationResult {
        val res = CubeValidator.validate(_uiState.value.inputState)
        _uiState.update { it.copy(validationResult = res, solveError = null) }
        return res
    }

    fun solveCurrentInput(onSuccess: () -> Unit) {
        val state = _uiState.value.inputState
        val validation = CubeValidator.validate(state)
        _uiState.update { it.copy(validationResult = validation, solveError = null) }
        if (validation !is ValidationResult.Valid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSolving = true, solveError = null) }
            runCatching {
                KociembaSolver.solve(state)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isSolving = false,
                        initialCubeForGuide = state,
                        solveResult = result
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSolving = false,
                        solveError = err.message ?: "Không thể tính toán lời giải"
                    )
                }
            }
        }
    }

    fun solveSpecificState(state: CubeState, onSuccess: () -> Unit) {
        val validation = CubeValidator.validate(state)
        if (validation !is ValidationResult.Valid) {
            _uiState.update { it.copy(inputState = state, validationResult = validation) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSolving = true, solveError = null) }
            runCatching {
                KociembaSolver.solve(state)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isSolving = false,
                        inputState = state,
                        validationResult = ValidationResult.Valid,
                        initialCubeForGuide = state,
                        solveResult = result
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSolving = false,
                        solveError = err.message ?: "Không thể tính toán lời giải"
                    )
                }
            }
        }
    }
}
