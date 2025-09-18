let currentSlideIndex = 0;
let animating = false;
let intervalId;

function showSlides(n) {
    const slides = document.getElementsByClassName("slides");
    const dots = document.getElementsByClassName("dot");

    if (n >= slides.length) { n = 0; }
    if (n < 0) { n = slides.length - 1; }

    if (animating || n === currentSlideIndex)
        return;

    animating = true;

    const currentSlide = slides[currentSlideIndex];
    const nextSlide = slides[n];

    currentSlide.style.transform = 'translateX(-100%)';
    nextSlide.style.display = "block";
    nextSlide.style.transform = 'translateX(100%)';

    requestAnimationFrame(() => {
        currentSlide.style.transition = 'transform 0.5s ease-in-out';
        nextSlide.style.transition = 'transform 0.5s ease-in-out';
        nextSlide.style.transform = 'translateX(0)';
    });

    for (let i = 0; i < dots.length; i++) {
        dots[i].classList.remove("active");
    }
    dots[n].classList.add("active");

    setTimeout(() => {
        currentSlide.style.display = "none";
        currentSlide.style.transform = 'none';
        currentSlideIndex = n;
        animating = false;
    }, 500);
}

function currentSlide(n) {
    showSlides(n - 1);
    resetInterval();
}

function resetInterval() {
    clearInterval(intervalId);
    intervalId = setInterval(() => {
        showSlides(currentSlideIndex + 1);
    }, 7000);
}

function initSlideshow() {
    const slides = document.getElementsByClassName("slides");
    for (let i = 0; i < slides.length; i++) {
        slides[i].style.transition = 'none';
        slides[i].style.transform = 'translateX(100%)';
    }

    slides[currentSlideIndex].style.transform = 'translateX(0)';
    slides[currentSlideIndex].style.display = 'block';

    slides[currentSlideIndex].offsetHeight;

    for (let i = 0; i < slides.length; i++) {
        slides[i].style.transition = 'transform 0.5s ease-in-out';
    }

    resetInterval();
}

initSlideshow();

document.querySelectorAll(".dot").forEach((button, index) => {
    button.addEventListener("click", function() {
        currentSlide(index + 1);
    });
});

document.getElementById("attendLessonBtn").addEventListener("click", function() {
    window.location.href = 'student';
});

document.getElementById("teacherLoginBtn").addEventListener("click", function() {
    window.location.href = 'login';
});

document.getElementById("adminLoginBtn").addEventListener("click", function() {
    window.location.href = 'admin';
});