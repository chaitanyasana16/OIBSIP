const books = [
  { id: 1, title: "The Great Gatsby", author: "F. Scott Fitzgerald", borrowed: false },
  { id: 2, title: "A Brief History of Time", author: "Stephen Hawking", borrowed: true },
  { id: 3, title: "The Alchemist", author: "Paulo Coelho", borrowed: false },
  { id: 4, title: "To Kill a Mockingbird", author: "Harper Lee", borrowed: false },
  { id: 5, title: "Atomic Habits", author: "James Clear", borrowed: true },
  { id: 6, title: "The Hobbit", author: "J. R. R. Tolkien", borrowed: false }
];
let borrowedView = false;

function render() {
  const query = document.querySelector("#search").value.toLowerCase();
  const visible = books.filter(book =>
    (!borrowedView || book.borrowed) &&
    (`${book.title} ${book.author}`).toLowerCase().includes(query)
  );
  document.querySelector("#bookGrid").innerHTML = visible.map(book => `
    <article class="book">
      <h3>${book.title}</h3>
      <p>${book.author}</p>
      <button class="${book.borrowed ? "return" : ""}" data-id="${book.id}">
        ${book.borrowed ? "Return book" : "Borrow book"}
      </button>
    </article>
  `).join("");
  document.querySelector("#totalCount").textContent = books.length;
  document.querySelector("#borrowedCount").textContent = books.filter(book => book.borrowed).length;
}

document.querySelector("#bookGrid").addEventListener("click", (event) => {
  if (!event.target.dataset.id) return;
  const book = books.find(item => item.id === Number(event.target.dataset.id));
  book.borrowed = !book.borrowed;
  render();
});

document.querySelector("#search").addEventListener("input", render);
document.querySelector("#showBorrowed").addEventListener("click", (event) => {
  borrowedView = true;
  document.querySelector("#viewTitle").textContent = "Borrowed books";
  document.querySelectorAll("nav button").forEach(button => button.classList.remove("active"));
  event.target.classList.add("active");
  render();
});
document.querySelector("aside nav button").addEventListener("click", (event) => {
  borrowedView = false;
  document.querySelector("#viewTitle").textContent = "Book catalog";
  document.querySelectorAll("nav button").forEach(button => button.classList.remove("active"));
  event.target.classList.add("active");
  render();
});
render();
