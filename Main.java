import java.util.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

class Book {
	private final String name, author, isbn;

	Book(String name, String author, String isbn) {
		this.name = name;
		this.isbn = isbn;
		this.author = author;
	}

	public String getName() {
		return name;
	}

	public String getIsbn() {
		return isbn;
	}

	public String getAuthor() {
		return author;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (o == null || getClass() != o.getClass())
			return false;
		Book other = (Book) o;
		return isbn.equals(other.isbn);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.isbn);
	}

	@Override
	public String toString() {
		return "Title: " + name + "\nAuthor: " + author + "\nISBN: " + isbn;
	}
}

interface BookRepository {
	void addBook(Book book);

	Book getBook(String isbn);

	Book searchBookIsbn(String isbn);

	List<Book> searchBookName(String name);

	List<Book> searchBookAuthor(String author);

	int getCopies(String isbn);

	void updateCopies(String isbn, int count);

	List<Book> getAll();
}

class InMemoryBookRepository implements BookRepository {
	private Map<String, Book> books;
	private Map<String, Integer> inventory;

	InMemoryBookRepository() {
		books = new HashMap<>();
		inventory = new HashMap<>();
	}

	public void addBook(Book book) {
		books.putIfAbsent(book.getIsbn(), book);
		this.updateCopies(book.getIsbn(), this.getCopies(book.getIsbn()) + 1);
	}

	public Book getBook(String isbn) {
		return books.get(isbn);
	}

	public Book searchBookIsbn(String isbn) {
		return books.get(isbn);
	}

	public List<Book> searchBookName(String name) {
		List<Book> res = new ArrayList<>();
		for (Book book : books.values()) {
			if (book.getName().contains(name)) {
				res.add(book);
			}
		}
		return res;
	}

	public List<Book> searchBookAuthor(String author) {
		List<Book> res = new ArrayList<>();
		for (Book book : books.values()) {
			if (book.getAuthor().contains(author)) {
				res.add(book);
			}
		}
		return res;
	}

	public List<Book> getAll() {
		return new ArrayList<>(books.values());
	}

	public int getCopies(String isbn) {
		return inventory.get(isbn) == null ? 0 : inventory.get(isbn);
	}

	public void updateCopies(String isbn, int count) {
		inventory.put(isbn, count);
	}
}

class Due {
	private LocalDate dueDate;
	private String isbn;
	private int days;

	Due(String isbn, int days) {
		this.isbn = isbn;
		this.days = days;
		this.dueDate = LocalDate.now().plusDays(this.days);
	}

	public LocalDate getDueDate() {
		return dueDate;
	}

	public String getDueBook() {
		return isbn;
	}

	public void renew() {
		this.dueDate = LocalDate.now().plusDays(this.days);
	}
}

class Member {
	private String memberId;
	private String role;
	private Map<String, Due> slips;
	private int bookLimit;
	private int daysLimit;
	private double finePerDay;

	Member(String memberId, String role, int limit, int days, double finePerDay) {
		this.memberId = memberId;
		this.role = role;
		this.bookLimit = limit;
		this.daysLimit = days;
		slips = new HashMap<>();
		this.finePerDay = finePerDay;
	}

	public String getMemberId() {
		return memberId;
	}

	public String getRole() {
		return role;
	}

	public boolean hasBorrowed(String isbn) {
		return slips.containsKey(isbn);
	}

	public boolean addBorrows(String isbn) {
		if (slips.containsKey(isbn)) {
			slips.get(isbn).renew(); // repeat borrow of same book = renewal
			return true;
		}
		if (slips.size() >= bookLimit) {
			System.out.println("book borrow limit exceeded");
			return false;
		}
		slips.put(isbn, new Due(isbn, daysLimit));
		return true;
	}

	public boolean deleteBorrows(String isbn) {
		Due d = slips.get(isbn);
		if (d == null) {
			System.out.println("this member has not borrowed that book");
			return false;
		}
		if (LocalDate.now().isAfter(d.getDueDate())) {
			double fine = calculateFine(isbn);
			System.out.println("fine of " + fine + " should be paid");
		}
		slips.remove(isbn);
		return true;
	}

	public double calculateFine(String isbn) {
		int daysDue = (int) (LocalDate.now().until(slips.get(isbn).getDueDate(), ChronoUnit.DAYS));
		return daysDue * finePerDay;
	}
}

interface MemberRepository {
	Member getMember(String memberId);

	void addMember(Member member);

	void removeMember(String memberId);

	List<Member> getAll();
}

class InMemoryMemberRepository implements MemberRepository {
	private Map<String, Member> members;

	InMemoryMemberRepository() {
		members = new HashMap<>();
	}

	public Member getMember(String memberId) {
		return members.get(memberId);
	}

	public void addMember(Member m) {
		if (members.containsKey(m.getMemberId()))
			System.out.println("member already exist");
		else
			members.put(m.getMemberId(), m);
	}

	public void removeMember(String memberId) {
		if (!members.containsKey(memberId))
			System.out.println("member does not exist");
		else
			members.remove(memberId);
	}

	public List<Member> getAll() {
		return new ArrayList<>(members.values());
	}
}

class Student extends Member {
	Student(String regNo) {
		super(regNo, "Student", 3, 15, 10.0);
	}
}

class Staff extends Member {
	String regNo;

	Staff(String regNo) {
		super(regNo, "Staff", 5, 30, 5);
	}
}

interface Notifier {
	void sendMsg(String msg);
}

class ConsoleNotifier implements Notifier {
	public void sendMsg(String msg) {
		IO.println(msg);
	}
}

class EmailNotifier implements Notifier {
	public void sendMsg(String msg) {
		IO.println("This is Email: " + msg);
	}
}

class Library {
	private MemberRepository members;
	private BookRepository books;
	private Notifier notifier;

	Library(MemberRepository members, BookRepository books, Notifier n) {
		this.members = members;
		this.books = books;
		this.notifier = n;
	}

	public void borrowBook(String memberId, String isbn) {
		Member m = members.getMember(memberId);
		if (m == null) {
			System.out.println("no member found");
			return;
		}
		if (books.getBook(isbn) == null) {
			System.out.println("no book found with ISBN: " + isbn);
			return;
		}
		if (m.hasBorrowed(isbn)) {
			m.addBorrows(isbn);
			notifier.sendMsg("Successfully renewed");
			return;
		}
		if (books.getCopies(isbn) <= 0) {
			System.out.println("no copies available right now");
			return;
		}
		if (m.addBorrows(isbn)) {
			books.updateCopies(isbn, books.getCopies(isbn) - 1);
			notifier.sendMsg("Successfully borrowed");
		}
	}

	public void returnBook(String memberId, String isbn) {
		Member m = members.getMember(memberId);
		if (m == null) {
			System.out.println("no member found");
			return;
		}
		if (m.deleteBorrows(isbn)) {
			books.updateCopies(isbn, books.getCopies(isbn) + 1);
			notifier.sendMsg("Successfully returned");
		}
	}
}

class Main {
	public static void main(String[] args) {
		IO.println("\n=== LIBRARY MANAGEMENT SYSTEM ===");
		BookRepository bookRepo = new InMemoryBookRepository();
		MemberRepository memberRepo = new InMemoryMemberRepository();
		Notifier notifier = new EmailNotifier();
		Library library = new Library(memberRepo, bookRepo, notifier);
		Member member;
		String memberId;
		loop: while (true) {
			IO.println();
			IO.println("1. Add Book        | 5. Search Books");
			IO.println("2. Register Member | 6. View All Books");
			IO.println("3. Borrow Book     | 7. Remove Member");
			IO.println("4. Return Book     | 8. List Members");
			IO.println("0. Exit");
			try {
				int choice = Integer.parseInt(IO.readln("Enter Your Choice: "));
				switch (choice) {
					case 1 -> {
						String name = IO.readln("enter title of the book: ");
						String author = IO.readln("enter author of the book: ");
						String isbn = IO.readln("enter isbn of book: ");
						Book newBook = new Book(name, author, isbn);
						bookRepo.addBook(newBook);
					}
					case 2 -> {
						String regNo;
						int ch = Integer.parseInt(IO.readln("select your role 1.Teacher 2.Student 3.Other\n"));
						switch (ch) {
							case 1:
								regNo = IO.readln("enter your regNo: ");
								member = new Staff(regNo);
								memberRepo.addMember(member);
								break;
							case 2:
								regNo = IO.readln("enter your regNo: ");
								member = new Student(regNo);
								memberRepo.addMember(member);
								break;
							default:
								String id = UUID.randomUUID().toString().split("-")[0];
								member = new Member(id, "visiter", 1, 10, 30);
								memberRepo.addMember(member);
								break;
						}
					}
					case 3 -> {
						memberId = IO.readln("enter your memberId");
						String req_isbn = IO.readln("enter the isbn");
						library.borrowBook(memberId, req_isbn);
					}
					case 4 -> {
						memberId = IO.readln("enter your member Id");
						String res_isbn = IO.readln("enter isbn");
						library.returnBook(memberId, res_isbn);
					}
					case 5 -> {
						int ch2 = Integer.parseInt(IO.readln("Search by 1. Isbn 2. Title 3. Author"));
						switch (ch2) {
							case 1 -> {
								String isbn = IO.readln("Enter ISBN: ");
								Book book = bookRepo.searchBookIsbn(isbn);
								if (book != null) {
									IO.println("Book Found: " + book);
								} else {
									IO.println("No book found with ISBN: " + isbn);
								}
							}
							case 2 -> {
								String name = IO.readln("Enter Title: ");
								List<Book> results = bookRepo.searchBookName(name);
								if (results.isEmpty()) {
									IO.println("No books found matching title: " + name);
								} else {
									results.forEach(IO::println);
								}
							}
							case 3 -> {
								String author = IO.readln("Enter Author: ");
								List<Book> results = bookRepo.searchBookAuthor(author);
								if (results.isEmpty()) {
									IO.println("No books found for author: " + author);
								} else {
									results.forEach(IO::println);
								}
							}
							default -> IO.println("Invalid search option! Please choose 1, 2, or 3.");
						}
					}
					case 6 -> {
						List<Book> books = bookRepo.getAll();
						for (Book book : books) {
							System.out.println("Title: " + book.getName());
							System.out.println("Author: " + book.getAuthor());
							System.out.println("ISBN: " + book.getIsbn());
							System.out.println("Qty: " + bookRepo.getCopies(book.getIsbn()));
						}
					}
					case 7 -> {
						memberId = IO.readln("enter memberId to delete");
						memberRepo.removeMember(memberId);
						IO.println("removed successfully");
					}
					case 8 -> {
						List<Member> members = memberRepo.getAll();
						for (Member m : members) {
							IO.println("MemberId: " + m.getMemberId());
							IO.println("Role: " + m.getRole());
						}
					}
					case 0 -> {
						break loop;
					}

				}
			} catch (NumberFormatException e) {
				IO.println("Invalid input : " + e.getMessage());
			} catch (Exception e) {
				IO.println(e.getMessage());
			}
		}
	}
}