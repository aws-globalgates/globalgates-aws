// 공통 우측 사이드바(common/footer)의 팔로우 추천 · 주요 뉴스를 채운다.
// 메인 페이지는 main/event.js가 따로 채우므로 이 파일은 footer 프래그먼트를 쓰는 페이지에서만 로드된다.
(function () {
    const sidebar = document.getElementById("trendSidebar");
    if (!sidebar) return;
    const memberId = sidebar.dataset.memberId;
    const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"}[c]));

    const newsList = sidebar.querySelector("#newsFeedList");
    if (newsList && !newsList.children.length) {
        fetch("/api/main/news/latest")
            .then((r) => (r.ok ? r.json() : []))
            .then((items) => {
                if (!items || !items.length) {
                    newsList.innerHTML = '<p class="sidebarEmptyText">뉴스가 없습니다.</p>';
                    return;
                }
                newsList.innerHTML = items.slice(0, 3).map((n) => `
                    <a class="newsFeedItem" href="/news/detail/${n.id}">
                        <div class="newsFeedContent">
                            <h3 class="newsFeedHeadline">${esc(n.newsTitle)}</h3>
                            <p class="newsFeedSummary">${esc(n.newsContent)}</p>
                        </div>
                    </a>`).join("");
            })
            .catch(() => {});
    }

    const card = sidebar.querySelector(".suggestionCard");
    if (card && memberId) {
        fetch(`/api/main/follows/${memberId}/suggestions`)
            .then((r) => (r.ok ? r.json() : []))
            .then((members) => {
                if (!members || !members.length) return;
                card.querySelectorAll(".suggestionItem").forEach((el) => el.remove());
                const moreLink = card.querySelector(".suggestionLink");
                members.slice(0, 3).forEach((m) => {
                    const a = document.createElement("a");
                    a.className = "suggestionItem trend-item";
                    a.href = `/mypage?memberId=${m.id}`;
                    a.innerHTML =
                        `<div class="suggestionAvatar"><img class="suggestionAvatarImg" src="${esc(m.fileName || "/images/profile/default_image.png")}" alt="" /></div>` +
                        `<div class="suggestionProfile">` +
                        `<span class="suggestionName">${esc(m.memberName)}</span>` +
                        `<span class="sidebar-user-handle">${esc(m.memberHandle)}</span>` +
                        `</div>`;
                    card.insertBefore(a, moreLink);
                });
            })
            .catch(() => {});
    }
})();
