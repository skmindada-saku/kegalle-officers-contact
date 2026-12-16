package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.viewmodel.ContactFormState

@Composable
fun ContactFormDialog(
  state: ContactFormState,
  onDismiss: () -> Unit,
  onSave: (displayName: String, mobileNumber: String) -> Unit,
) {
  if (!state.isVisible) return

  val neo = LocalNeoColors.current
  val editing = state.editingContact
  var displayName by rememberSaveable(editing?.id) { mutableStateOf(editing?.displayName.orEmpty()) }
  var mobileNumber by
    rememberSaveable(editing?.id) { mutableStateOf(editing?.mobileNumber.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text =
          if (editing == null) stringResource(R.string.title_add_contact)
          else stringResource(R.string.title_edit_contact),
        style = MaterialTheme.typography.titleLarge,
        color = neo.textPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text(stringResource(R.string.label_display_name)) },
          placeholder = { Text(stringResource(R.string.hint_display_name)) },
          singleLine = false,
          maxLines = 2,
          enabled = !state.isSaving,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = PoliceRoyalBlue,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth().testTag("display_name_input"),
        )

        OutlinedTextField(
          value = mobileNumber,
          onValueChange = { mobileNumber = it },
          label = { Text(stringResource(R.string.label_mobile_number)) },
          placeholder = { Text(stringResource(R.string.hint_mobile_number)) },
          singleLine = true,
          enabled = !state.isSaving,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = PoliceRoyalBlue,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Phone,
              imeAction = ImeAction.Done,
            ),
          modifier = Modifier.fillMaxWidth().testTag("mobile_number_input"),
        )

        if (!state.errorMessage.isNullOrBlank()) {
          Text(
            text = state.errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(displayName, mobileNumber) },
        enabled = !state.isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = PoliceRoyalBlue),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("save_contact_button"),
      ) {
        if (state.isSaving) {
          CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      Row {
        TextButton(
          onClick = onDismiss,
          enabled = !state.isSaving,
          modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_contact_button"),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
      }
    },
  )
}
