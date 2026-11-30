import { faArrowLeft } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import type { ReactNode } from "react";
import { Link } from "react-router";

type PageLayoutProps = {
  title: string;
  children: ReactNode;
};

function PageLayout({ title, children }: PageLayoutProps) {
  return (
    <main className="min-h-full bg-gray-100 px-4 py-6">
      <div className="mx-auto max-w-2xl">
        <Link
          to="/"
          className="mb-4 inline-flex items-center gap-2 text-sm font-semibold text-primary hover:underline"
        >
          <FontAwesomeIcon icon={faArrowLeft} />
          Mapa
        </Link>
        <section className="rounded-2xl bg-white p-5 shadow-lg">
          <h1 className="mb-4 text-xl font-bold">{title}</h1>
          {children}
        </section>
      </div>
    </main>
  );
}

export default PageLayout;
