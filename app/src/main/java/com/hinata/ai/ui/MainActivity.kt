@Composable
fun HinataScreen(
    engine: AssistantEngine,
    onMic: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onBubbleOn: () -> Unit,
    onBubbleOff: () -> Unit,
    onReadScreen: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val state by engine.state
    val context = LocalContext.current

    val backgroundBitmap = remember(engine.settings.backgroundUri) {
        val path = engine.settings.backgroundUri
        if (path.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(path))?.use {
                BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        }.getOrNull()
    }

    Box(Modifier.fillMaxSize()) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(2.dp)
                    .alpha(0.8f)
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x3305070D), Color(0x550B1220))
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HINATA AI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7FF3FF))
                OutlinedButton(onClick = onOpenSettings) { Text("Settings") }
            }
            Text(
                state.name.lowercase().replaceFirstChar { it.uppercase() },
                color = Color(0xFF8AA0B8), fontSize = 13.sp
            )

            AvatarOrb(state, avatarPath = engine.settings.avatarUri)
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                items(engine.messages) { msg ->
                    val bg = if (msg.fromUser) Color(0xDD13324A) else Color(0xDD111A2B)
                    Text(
                        msg.text,
                        color = Color.White,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .fillMaxWidth()
                            .background(bg, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type or speak…") },
                    singleLine = true
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onSend(input); input = "" }) { Text("Send") }
            }

            Spacer(Modifier.height(10.dp))
            MicButton(onClick = onMic)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                OutlinedButton(onClick = onStop) { Text("Stop") }
                OutlinedButton(onClick = onReadScreen) { Text("Screen पढ़ो") }
                OutlinedButton(onClick = onBubbleOn) { Text("Bubble ON") }
                OutlinedButton(onClick = onBubbleOff) { Text("Bubble OFF") }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text("Accessibility चालू करें")
            }
        }
    }
}
