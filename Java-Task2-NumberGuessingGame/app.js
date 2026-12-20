let secret;
let tries;

function newGame() {
  secret = Math.floor(Math.random() * 100) + 1;
  tries = 0;
  document.querySelector("#guess").value = "";
  document.querySelector("#message").textContent = "Ready to play?";
  document.querySelector("#progress").style.width = "0";
  document.querySelector("#guess").disabled = false;
  document.querySelector("#submitGuess").disabled = false;
}

document.querySelector("#submitGuess").addEventListener("click", () => {
  const guess = Number(document.querySelector("#guess").value);
  if (!guess || guess < 1 || guess > 100) {
    document.querySelector("#message").textContent = "Enter a number from 1 to 100.";
    return;
  }
  tries++;
  document.querySelector("#progress").style.width = `${tries / 7 * 100}%`;
  if (guess === secret) {
    document.querySelector("#message").textContent = `Correct! The number was ${secret}.`;
  } else if (tries >= 7) {
    document.querySelector("#message").textContent = `Out of tries! The number was ${secret}.`;
  } else {
    document.querySelector("#message").textContent = guess > secret ? "Too high. Try lower." : "Too low. Try higher.";
  }
  if (guess === secret || tries >= 7) {
    document.querySelector("#guess").disabled = true;
    document.querySelector("#submitGuess").disabled = true;
  }
});

document.querySelector("#newGame").addEventListener("click", newGame);
newGame();
